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
    if (!rule.os || rule.os.name === currentOs) allowed = rule.action === 'allow';
  }
  return allowed;
}

function mavenToPath(name) {
  const [group, artifact, version] = name.split(':');
  return `${group.replace(/\./g, '/')}/${artifact}/${version}/${artifact}-${version}.jar`;
}

async function sha1Matches(filePath, expected) {
  try {
    const data = await fs.readFile(filePath);
    return crypto.createHash('sha1').update(data).digest('hex') === expected;
  } catch { return false; }
}

async function downloadFile(url, destPath, expectedSha1 = null) {
  if (expectedSha1 && (await sha1Matches(destPath, expectedSha1))) return;
  if (!expectedSha1) {
    try { await fs.access(destPath); return; } catch {}
  }
  await fs.mkdir(path.dirname(destPath), { recursive: true });
  const res = await fetch(url, { headers: { 'User-Agent': 'ZeinLauncher/1.0' } });
  if (!res.ok) throw new Error(`Download failed (${res.status}): ${url}`);
  await fs.writeFile(destPath, Buffer.from(await res.arrayBuffer()));
}

async function runPool(items, concurrency, worker) {
  let i = 0;
  await Promise.all(Array.from({ length: concurrency }, async () => {
    while (i < items.length) await worker(items[i++]);
  }));
}

async function getReleaseVersions() {
  const res = await fetch(MANIFEST_URL);
  if (!res.ok) throw new Error('Failed to fetch Mojang manifest.');
  const data = await res.json();
  return data.versions.filter((v) => v.type === 'release').slice(0, 25).map((v) => ({ id: v.id, url: v.url }));
}

async function ensureZeinClientAndFabricApi(versionId, gameDir, onLog) {
  const modsDir = path.join(gameDir, 'mods');
  await fs.mkdir(modsDir, { recursive: true });

  // Copy bundled ZeinClient.jar
  const candidates = [
    path.join(process.resourcesPath || '', 'assets', 'ZeinClient.jar'),
    path.join(__dirname, '../../assets/ZeinClient.jar')
  ];
  for (const src of candidates) {
    try {
      await fs.access(src);
      await fs.copyFile(src, path.join(modsDir, 'ZeinClient.jar'));
      onLog('[ZEIN] Auto-installed built-in ZeinClient.jar into mods/');
      break;
    } catch {}
  }

  // Auto-download Fabric API from Modrinth if missing
  const existing = await fs.readdir(modsDir);
  if (!existing.some((f) => f.toLowerCase().startsWith('fabric-api'))) {
    try {
      const apiUrl = `https://api.modrinth.com/v2/project/P7dR8mSH/version?loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(`["${versionId}"]`)}`;
      const res = await fetch(apiUrl, { headers: { 'User-Agent': 'ZeinLauncher/1.0' } });
      const arr = await res.json();
      if (arr.length > 0 && arr[0].files?.length > 0) {
        const f = arr[0].files[0];
        await downloadFile(f.url, path.join(modsDir, f.filename));
        onLog(`[FABRIC] Auto-installed ${f.filename}`);
      }
    } catch (e) {
      onLog(`[WARN] Fabric API skip: ${e.message}`);
    }
  }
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
  await downloadFile(versionData.downloads.client.url, path.join(gameDir, 'versions', versionId, `${versionId}.jar`), versionData.downloads.client.sha1);

  const libTasks = versionData.libraries
    .filter((l) => isRuleAllowed(l.rules) && l.downloads?.artifact)
    .map((l) => ({
      url: l.downloads.artifact.url, sha1: l.downloads.artifact.sha1,
      dest: path.join(gameDir, 'libraries', l.downloads.artifact.path)
    }));

  let doneLibs = 0;
  await runPool(libTasks, 8, async (t) => {
    await downloadFile(t.url, t.dest, t.sha1);
    doneLibs++;
    onProgress(20 + Math.floor((doneLibs / libTasks.length) * 30), `Libraries (${doneLibs}/${libTasks.length})`);
  });

  // Fabric Loader auto-install
  let fabricProfile = null;
  try {
    onProgress(52, 'Installing Fabric Loader...');
    const loaders = await (await fetch(`https://meta.fabricmc.net/v2/versions/loader/${versionId}`)).json();
    if (loaders.length > 0) {
      const lVer = loaders[0].loader.version;
      fabricProfile = await (await fetch(`https://meta.fabricmc.net/v2/versions/loader/${versionId}/${lVer}/profile/json`)).json();
      const fabLibs = (fabricProfile.libraries || []).map((l) => {
        const rel = mavenToPath(l.name);
        const base = (l.url || 'https://libraries.minecraft.net/').replace(/\/?$/, '/');
        return { url: base + rel, dest: path.join(gameDir, 'libraries', rel), name: l.name };
      });
      await runPool(fabLibs, 6, (t) => downloadFile(t.url, t.dest));
      fabricProfile._resolvedLibs = fabLibs;
      onLog(`[FABRIC] Loader ${lVer} ready.`);
    }
  } catch (e) {
    onLog(`[WARN] Fabric skip: ${e.message}`);
  }

  await ensureZeinClientAndFabricApi(versionId, gameDir, onLog);

  const idx = versionData.assetIndex;
  const idxPath = path.join(gameDir, 'assets', 'indexes', `${idx.id}.json`);
  await downloadFile(idx.url, idxPath, idx.sha1);
  const objects = Object.values(JSON.parse(await fs.readFile(idxPath, 'utf-8')).objects);

  let doneAssets = 0;
  await runPool(objects, 12, async (obj) => {
    const prefix = obj.hash.substring(0, 2);
    await downloadFile(`${RESOURCES_URL}/${prefix}/${obj.hash}`, path.join(gameDir, 'assets', 'objects', prefix, obj.hash), obj.hash);
    doneAssets++;
    if (doneAssets % 50 === 0 || doneAssets === objects.length) {
      onProgress(60 + Math.floor((doneAssets / objects.length) * 35), `Assets (${doneAssets}/${objects.length})`);
    }
  });

  versionData._fabricProfile = fabricProfile;
  return versionData;
}

module.exports = { getReleaseVersions, prepareVersionFiles };
