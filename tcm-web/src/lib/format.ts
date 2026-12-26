export function formatNumber(value: number | null | undefined): string {
  if (value === null || value === undefined) {
    return '—';
  }
  return new Intl.NumberFormat('zh-CN').format(value);
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return '—';
  }
  return value.length >= 16 ? value.slice(0, 16) : value;
}

export function formatDate(value: string | null | undefined): string {
  if (!value) {
    return '—';
  }
  return value.slice(0, 10);
}

function decodeEntities(input: string): string {
  if (typeof DOMParser === 'undefined') {
    return input
      .replace(/&nbsp;/g, ' ')
      .replace(/&lt;/g, '<')
      .replace(/&gt;/g, '>')
      .replace(/&amp;/g, '&')
      .replace(/&#39;/g, "'")
      .replace(/&quot;/g, '"');
  }
  const parser = new DOMParser();
  const doc = parser.parseFromString('<body>' + input + '</body>', 'text/html');
  return doc.body.textContent ?? '';
}

/**
 * 原内容是旧网站抓取文本，可能带 [br]、<br>、&nbsp; 等。
 * 这里只产出纯文本，交给 React 文本节点渲染，绝不走 innerHTML。
 */
export function normalizeSourceText(raw: string | null | undefined): string {
  if (!raw) {
    return '';
  }
  let text = raw
    .replace(/<(script|style)[^>]*>[\s\S]*?<\/\1>/gi, ' ')
    .replace(/\[imgz\][\s\S]*?\[\/imgz\]/gi, ' ')
    .replace(/\[img\][\s\S]*?\[\/img\]/gi, ' ')
    .replace(/\[br\s*\]/gi, '\n')
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/p\s*>/gi, '\n\n')
    .replace(/<[^>]+>/g, '')
    .replace(/\[\/?b\]/gi, '')
    .replace(/\[[A-Za-z][^\]]{0,40}\]/g, '');
  text = decodeEntities(text);
  return text
    .replace(/\r\n?/g, '\n')
    .replace(/\u00a0/g, ' ')
    .replace(/[ \t]+/g, ' ')
    .replace(/\n[ \t]+/g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim();
}

export function splitParagraphs(text: string): string[] {
  return text
    .split(/\n{2,}/)
    .map((part) => part.trim())
    .filter(Boolean);
}

export function shortText(value: string | null | undefined, max = 96): string {
  if (!value) {
    return '';
  }
  return value.length > max ? value.slice(0, max) + '…' : value;
}

export function attributeText(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return '—';
  }
  if (typeof value === 'object') {
    return JSON.stringify(value, null, 2);
  }
  return String(value);
}
