import { Sandbox } from '@vercel/sandbox';

async function startJava(sandbox) {
  await sandbox.runCommand({
    cmd: 'java', args: ['-cp', 'build:lib/*', 'App', '8080'],
    cwd: '/vercel/studytutor', detached: true,
    env: { STUDYTUTOR_PRIVATE_LIBRARIES: '1', OPENROUTER_API_KEY: process.env.OPENROUTER_API_KEY || '' }
  });
  const ready = await sandbox.runCommand({
    cmd: 'curl', args: ['--silent', '--fail', '--retry', '8', '--retry-connrefused',
      '--retry-delay', '1', 'http://localhost:8080/api/health']
  });
  if (ready.exitCode !== 0) throw new Error('Java did not become ready.');
}

export default {
  async fetch(request) {
    const url = new URL(request.url);
    const endpoint = url.searchParams.get('endpoint') ?? url.pathname.slice('/api/'.length);
    if (!/^[a-zA-Z0-9_-]+(?:\/[a-zA-Z0-9_-]+)*$/.test(endpoint)) {
      return Response.json({ error: 'Unknown API endpoint.' }, { status: 404 });
    }
    try {
      const sandbox = await Sandbox.get({
        name: 'studytutor-library', resume: true, onResume: startJava
      });
      const upstream = await fetch(sandbox.domain(8080) + '/api/' + endpoint, {
        method: request.method,
        headers: { cookie: (request.headers.get('cookie') || '').split(';').map(s => s.trim()).find(s => /^__Host-studytutor=[a-f0-9]{64}$/.test(s)) || '', 'content-type': request.headers.get('content-type') || 'application/octet-stream' },
        body: request.body ? await request.arrayBuffer() : undefined
      });
      const headers = new Headers({ 'Cache-Control': 'no-store' });
      for (const name of ['content-type', 'content-disposition', 'set-cookie']) {
        if (upstream.headers.has(name)) headers.set(name, upstream.headers.get(name));
      }
      return new Response(upstream.body, { status: upstream.status, headers });
    } catch (error) {
      console.error('Java service unavailable:', error.name, error.message);
      return Response.json({ error: 'The Java service is starting. Try again shortly.' }, { status: 503 });
    }
  }
};
