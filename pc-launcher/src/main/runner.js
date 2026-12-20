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

  const cp = versionData.libraries
    .filter((l) => isRuleAllowed(l.rules) && l.downloads?.artifact)
    .map((l) => path.join(gameDir, 'libraries', l.downloads.artifact.path));
  cp.push(path.join(gameDir, 'versions', versionId, `${versionId}.jar`));

  const args = [
    '-Xms512M',
    `-Xmx${ramMB}M`,
    `-Djava.library.path=${path.join(gameDir, 'versions', versionId, 'natives')}`,
    '-cp',
    cp.join(sep),
    versionData.mainClass,
    '--username', playerName,
    '--version', `ZeinLauncher-${versionId}`,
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
