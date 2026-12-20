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
  for (const r of rules) {
    if (!r.os || r.os.name === osName) allowed = r.action === 'allow';
  }
  return allowed;
}

async function launchMinecraft({ versionData, gameDir, ramMB, javaPath, playerName, onLog }) {
  const sep = process.platform === 'win32' ? ';' : ':';
  const versionId = versionData.id;
  const fabric = versionData._fabricProfile;

  const cpMap = new Map();
  if (fabric && fabric._resolvedLibs) {
    for (const fl of fabric._resolvedLibs) {
      const ga = fl.name.split(':').slice(0, 2).join(':');
      cpMap.set(ga, fl.dest);
    }
  }
  for (const lib of versionData.libraries) {
    if (!isRuleAllowed(lib.rules) || !lib.downloads?.artifact) continue;
    const ga = lib.name ? lib.name.split(':').slice(0, 2).join(':') : lib.downloads.artifact.path;
    if (!cpMap.has(ga)) {
      cpMap.set(ga, path.join(gameDir, 'libraries', lib.downloads.artifact.path));
    }
  }

  const cp = Array.from(cpMap.values());
  cp.push(path.join(gameDir, 'versions', versionId, `${versionId}.jar`));
  const mainClass = fabric?.mainClass || versionData.mainClass;

  const args = [
    '-Xms512M',
    `-Xmx${ramMB}M`,
    `-Djava.library.path=${path.join(gameDir, 'versions', versionId, 'natives')}`,
    '-cp',
    cp.join(sep),
    mainClass,
    '--username', playerName,
    '--version', `ZeinClient-${versionId}`,
    '--gameDir', gameDir,
    '--assetsDir', path.join(gameDir, 'assets'),
    '--assetIndex', versionData.assetIndex.id,
    '--uuid', '00000000-0000-0000-0000-000000000000',
    '--accessToken', '0',
    '--userType', 'msa',
    '--versionType', 'ZeinClient'
  ];

  const proc = spawn(javaPath, args, { cwd: gameDir });
  proc.stdout.on('data', (d) => onLog(d.toString().trim()));
  proc.stderr.on('data', (d) => onLog(`[MC] ${d.toString().trim()}`));
  proc.on('close', (code) => onLog(`[ZEIN] Game exited (${code})`));
}

module.exports = { launchMinecraft };
