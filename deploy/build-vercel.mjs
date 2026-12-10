import { cp, mkdir, writeFile } from 'node:fs/promises';

const origin = new URL(process.env.STUDYTUTOR_BACKEND_URL);
if (origin.protocol !== 'https:' || origin.username || origin.password ||
    origin.pathname !== '/' || origin.search || origin.hash) {
  throw new Error('Set STUDYTUTOR_BACKEND_URL to the HTTPS origin of your Java server.');
}
const output = '.vercel/output';
await mkdir(output, { recursive: true });
await cp('web', output + '/static', { recursive: true });
await writeFile(output + '/config.json', JSON.stringify({
  version: 3,
  routes: [
    { src: '/api/(.*)', dest: origin.origin + '/api/$1' },
    { handle: 'filesystem' }
  ]
}, null, 2));
