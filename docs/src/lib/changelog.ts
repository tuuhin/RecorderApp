import raw from '../../../CHANGELOG.md?raw';

export interface ChangelogSection {
  title: string;
  items: string[];
}

export interface ChangelogRelease {
  version: string;
  date: string | null;
  intro: string[];
  sections: ChangelogSection[];
}

export interface Changelog {
  intro: string[];
  releases: ChangelogRelease[];
}

function paragraphsFromLines(lines: string[]): string[] {
  const result: string[] = [];
  let buffer: string[] = [];

  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed) {
      if (buffer.length) {
        result.push(buffer.join(' '));
        buffer = [];
      }
      continue;
    }
    buffer.push(trimmed);
  }
  if (buffer.length) result.push(buffer.join(' '));
  return result;
}

function parseReleaseBody(lines: string[]): {
  paragraphs: string[];
  sections: ChangelogSection[];
} {
  const paragraphs: string[] = [];
  const sections: ChangelogSection[] = [];
  let sectionTitle: string | null = null;
  let paraLines: string[] = [];
  let items: string[] = [];
  let item: string[] = [];

  const flushItem = () => {
    if (item.length) {
      items.push(item.join(' '));
      item = [];
    }
  };

  const flushParagraph = () => {
    paragraphs.push(...paragraphsFromLines(paraLines));
    paraLines = [];
  };

  const flushSection = () => {
    if (sectionTitle === null) return;
    flushItem();
    sections.push({ title: sectionTitle, items });
    items = [];
    item = [];
  };

  for (const line of lines) {
    const trimmed = line.trim();
    if (/^###\s+/.test(line)) {
      if (sectionTitle === null) flushParagraph();
      else flushSection();
      sectionTitle = line.replace(/^###\s+/, '').trim();
      continue;
    }
    if (sectionTitle === null) {
      paraLines.push(line);
      continue;
    }
    if (!trimmed) {
      flushItem();
      continue;
    }
    const bullet = trimmed.match(/^[-*]\s+(.*)$/);
    if (bullet) {
      flushItem();
      item.push(bullet[1]);
    } else {
      item.push(trimmed);
    }
  }

  if (sectionTitle === null) {
    flushParagraph();
  } else {
    flushSection();
  }

  return { paragraphs, sections };
}

function buildRelease(release: {
  version: string;
  date: string | null;
  lines: string[];
}): ChangelogRelease {
  const { paragraphs, sections } = parseReleaseBody(release.lines);
  return {
    version: release.version,
    date: release.date,
    intro: paragraphs,
    sections,
  };
}

export function parseChangelog(source: string): Changelog {
  const lines = source.replace(/\r\n?/g, '\n').split('\n');
  const introLines: string[] = [];
  const releases: ChangelogRelease[] = [];
  let release: { version: string; date: string | null; lines: string[] } | null = null;

  for (const line of lines) {
    const releaseMatch = line.match(/^##\s+(?:\[([^\]]+)\]|(.+?))(?:\s+-\s+(.+?))?\s*$/);
    if (releaseMatch) {
      if (release) releases.push(buildRelease(release));
      release = {
        version: (releaseMatch[1] ?? releaseMatch[2] ?? '').trim(),
        date: releaseMatch[3]?.trim() ?? null,
        lines: [],
      };
      continue;
    }
    if (/^#\s+/.test(line)) continue;
    if (release) release.lines.push(line);
    else introLines.push(line);
  }
  if (release) releases.push(buildRelease(release));

  return { intro: paragraphsFromLines(introLines), releases };
}

const escapeHtml = (value: string) =>
  value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');

export function renderInline(text: string): string {
  const escaped = escapeHtml(text);
  const linked = escaped.replace(
    /\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g,
    '<a href="$2" rel="noopener">$1</a>',
  );
  return linked.replace(/`([^`]+)`/g, '<code>$1</code>');
}

export const changelog = parseChangelog(raw);
