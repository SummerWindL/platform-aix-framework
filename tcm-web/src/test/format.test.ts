import { describe, expect, it } from 'vitest';

import {
  attributeText,
  formatDateTime,
  formatNumber,
  normalizeSourceText,
  shortText,
  splitParagraphs,
} from '../lib/format';

describe('format helpers', () => {
  it('formats numbers with zh-CN grouping', () => {
    expect(formatNumber(318811)).toBe('318,811');
    expect(formatNumber(0)).toBe('0');
    expect(formatNumber(undefined)).toBe('—');
  });

  it('turns legacy [br], HTML breaks, entities and tags into safe plain text', () => {
    const raw = '第一段[br]第二段&nbsp;尾<br><b>重点</b><script>alert(1)</script>[br][br]第三段';
    const text = normalizeSourceText(raw);

    expect(text).toContain('第一段\n第二段 尾\n重点');
    expect(text).not.toContain('<script');
    expect(text).not.toContain('alert(1)');
    expect(text).toContain('第三段');
  });

  it('strips legacy bold/img BBcode from category profile text', () => {
    const raw = '[b]沈丕安：药食同源[/b]\r\n[imgz]shenpian.jpg[alt]沈丕安教授[/alt][/imgz]\r\n正文&nbsp;段落';
    const text = normalizeSourceText(raw);
    expect(text).toContain('沈丕安：药食同源');
    expect(text).toContain('正文 段落');
    expect(text).not.toContain('[b]');
    expect(text).not.toContain('shenpian.jpg');
    expect(text).not.toContain('[alt]');
  });

  it('splits paragraphs and shortens with an ellipsis', () => {
    expect(splitParagraphs('a\n\n b \n\n\n c')).toEqual(['a', 'b', 'c']);
    expect(shortText('123456', 4)).toBe('1234…');
    expect(shortText(null)).toBe('');
    expect(formatDateTime('2026-12-21 09:50:41')).toBe('2026-12-21 09:50');
    expect(attributeText(null)).toBe('—');
  });
});
