const fs = require('fs/promises');
const path = require('path');
const crypto = require('crypto');

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const RESOURCES_URL = 'https://resources.download.minecraft.net';

function getOsName() {
  if (process.platform === 'win32') return 'windows';
  if (process.platform === 'darwin') return 'osx';
  return 'linux';
}

function isRuleAllowed(rules) {
  if (!rules || rules.length === 0) return true;
  const currentOs = getOsName();
  let allowed = false;
  for (const rule of rules) {
    if (!rule.os || rule.os.name === currentOs) {
      allowed = rule.action === 'allow';
    }
  }
  return allowed;
}

async function sha1Matches(filePath, expected) {
  try {
    const data = await fs.readFile(filePath);
    return crypto.createHash('sha1').update(data).digest('hex') === expected;
  } catch {
    return false;
  }
}

async function downloadFile(url, destPath, expectedSha1 = null) {
  if (expectedSha1 && (await sha1Matches(destPath, expectedSha1))) return;
  await fs.mkdir(path.dirname(destPath), { recursive: true });
  const res = await fetch(url);
  if (!res.ok) throw new Error(`Download failed (${res.status}): ${url}`);
  await fs.writeFile(destPath, Buffer.from(await res.arrayBuffer()));
}

async function runPool(items, concurrency, worker) {
  let i = 0;
  await Promise.all(
    Array.from({ length: concurrency }, async () => {
      while (i < items.length) await worker(items[i++]);
    })
  );
}

async function getReleaseVersions() {
  const res = await fetch(MANIFEST_URL);
  if (!res.ok) throw new Error('Failed to fetch Mojang manifest.');
  const data = await res.json();
  return data.versions
    .filter((v) => v.type === 'release')
    .slice(0, 25)
    .map((v) => ({ id: v.id, url: v.url }));
}

async function prepareVersionFiles(versionId, gameDir, onLog, onProgress) {
  onProgress(5, 'Fetching Mojang manifest...');
  const manifest = await (await fetch(MANIFEST_URL)).json();
  const entry = manifest.versions.find((v) => v.id === versionId);
  if (!entry) throw new Error(`Version ${versionId} not found.`);

  const versionJsonPath = path.join(gameDir, 'versions', versionId, `${versionId}.json`);
  await downloadFile(entry.url, versionJsonPath, entry.sha1);
  const versionData = JSON.parse(await fs.readFile(versionJsonPath, 'utf-8'));

  onProgress(15, `Downloading ${versionId}.jar...`);
  const clientJar = path.join(gameDir, 'versions', versionId, `${versionId}.jar`);
  await downloadFile(versionData.downloads.client.url, clientJar, versionData.downloads.client.sha1);
  onLog('[ZEIN] Client JAR ready.');

  const libTasks = versionData.libraries
    .filter((l) => isRuleAllowed(l.rules) && l.downloads?.artifact)
    .map((l) => ({
      url: l.downloads.artifact.url,
      sha1: l.downloads.artifact.sha1,
      dest: path.join(gameDir, 'libraries', l.downloads.artifact.path)
    }));

  let doneLibs = 0;
  await runPool(libTasks, 8, async (t) => {
    await downloadFile(t.url, t.dest, t.sha1);
    doneLibs++;
    onProgress(20 + Math.floor((doneLibs / libTasks.length) * 40), `Libraries (${doneLibs}/${libTasks.length})`);
  });
  onLog(`[ZEIN] Libraries verified (${libTasks.length}).`);

  const idx = versionData.assetIndex;
  const idxPath = path.join(gameDir, 'assets', 'indexes', `${idx.id}.json`);
  await downloadFile(idx.url, idxPath, idx.sha1);
  const objects = Object.values(JSON.parse(await fs.readFile(idxPath, 'utf-8')).objects);

  let doneAssets = 0;
  await runPool(objects, 12, async (obj) => {
    const prefix = obj.hash.substring(0, 2);
    await downloadFile(
      `${RESOURCES_URL}/${prefix}/${obj.hash}`,
      path.join(gameDir, 'assets', 'objects', prefix, obj.hash),
      obj.hash
    );
    doneAssets++;
    if (doneAssets % 50 === 0 || doneAssets === objects.length) {
      onProgress(60 + Math.floor((doneAssets / objects.length) * 35), `Assets (${doneAssets}/${objects.length})`);
    }
  });
  onLog(`[ZEIN] Assets ready (${objects.length}).`);
  return versionData;
}

module.exports = { getReleaseVersions, prepareVersionFiles };
