import { build } from 'esbuild';

await build({
  entryPoints: ['hosting/bridge.js'],
  outfile: 'hosting/runtime.mjs',
  bundle: true,
  platform: 'node',
  target: 'node24',
  format: 'esm',
  banner: { js: "import { createRequire } from 'node:module'; const require = createRequire(import.meta.url);" }
});
