const base = import.meta.env.BASE_URL.replace(/\/$/, '');

/** Build a site-absolute path that respects the configured `base`. */
export const url = (path = '') => `${base}/${path}`;
