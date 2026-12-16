// @ts-check
import { defineConfig } from 'astro/config';
import sitemap from '@astrojs/sitemap';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  site: 'https://tuuhin.github.io',
  base: '/RecorderApp',
  output: 'static',
  // Emit `privacy.html` rather than `privacy/index.html`, keeping existing URLs alive.
  build: { format: 'file' },
  integrations: [
    // `build.format: 'file'` emits `.html`, but the sitemap assumes extensionless URLs.
    sitemap({
      serialize(item) {
        const url = new URL(item.url);
        if (!url.pathname.endsWith('/') && !url.pathname.endsWith('.html')) {
          url.pathname = `${url.pathname}.html`;
          item.url = url.href;
        }
        return item;
      },
    }),
  ],
  vite: {
    plugins: [tailwindcss()],
  },
});
