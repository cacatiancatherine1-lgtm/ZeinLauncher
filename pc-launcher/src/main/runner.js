const { spawn } = require('child_process');
const path = require('path');

function getOsName() {
  if (process.platform === 'win32') return 'windows';
  if (process.platform === 'darwin') return 'osx';
  return 'linux';
}

function isRuleAllowed(rules) {
  if (!rules || rules.length === 0) return true;
  const osName = getOsName();
  let allowed = false;
  for (const r of rules) if (!r.os || r.os.name === osName) allowed = r.action === 'allow';
  return allowed;
}

async function launchMinecraft({ versionData, baseDir, gameDir, ramMB, javaPath, playerName, uuid, accessToken, onLog }) {
  const sep = process.platform === 'win32' ? ';' : ':';
  const shared = path.join(baseDir, 'shared');
  const versionId = versionData.id;
  const fabric = versionData._fabricProfile;

  const cpMap = new Map();
  if (fabric?._resolvedLibs) {
    for (const fl of fabric._resolvedLibs) cpMap.set(fl.name.split(':').slice(0, 2).join(':'), fl.dest);
  }
  for (const lib of versionData.libraries) {
    if (!isRuleAllowed(lib.rules) || !lib.downloads?.artifact) continue;
    const ga = lib.name ? lib.name.split(':').slice(0, 2).join(':') : lib.downloads.artifact.path;
    if (!cpMap.has(ga)) cpMap.set(ga, path.join(shared, 'libraries', lib.downloads.artifact.path));
  }

  const cp = Array.from(cpMap.values());
  cp.push(path.join(shared, 'versions', versionId, `${versionId}.jar`));

  const args = [
    '-Xms512M', `-Xmx${ramMB}M`,
    `-Djava.library.path=${path.join(shared, 'versions', versionId, 'natives')}`,
    '-cp', cp.join(sep), fabric?.mainClass || versionData.mainClass,
    '--username', playerName, '--version', `ZeinClient-${versionId}`,
    '--gameDir', gameDir, '--assetsDir', path.join(shared, 'assets'),
    '--assetIndex', versionData.assetIndex.id,
    '--uuid', uuid, '--accessToken', accessToken,
    '--userType', 'msa', '--versionType', 'ZeinClient'
  ];

  const proc = spawn(javaPath, args, { cwd: gameDir });
  proc.stdout.on('data', (d) => onLog(d.toString().trim()));
  proc.stderr.on('data', (d) => onLog(`[MC] ${d.toString().trim()}`));
  proc.on('close', (code) => onLog(`[ZEIN] Game exited (${code})`));
}

module.exports = { launchMinecraft };
