export type VlmDisplayContent = {
  title: string;
  description: string;
};

const TITLE_KEYS = new Set(['title', 'name', 'label', 'scenario', 'vlmScenario', '제목']);
const DESCRIPTION_KEYS = new Set([
  'description',
  'desc',
  'content',
  'message',
  'reason',
  'detail',
  'details',
  'summary',
  'explanation',
  '설명',
  '내용',
  '사유',
  '근거'
]);

export function getVlmDisplayContent(vlmResult: string | null | undefined, fallbackTitle = '', fallbackDescription = ''): VlmDisplayContent {
  const normalizedFallbackTitle = normalizeWhitespace(fallbackTitle) || '감지 이벤트';
  const normalizedFallbackDescription = normalizeWhitespace(fallbackDescription);
  const parsed = parseVlmJson(vlmResult);

  if (parsed !== null) {
    const title = normalizeWhitespace(findStringByKeys(parsed, TITLE_KEYS));
    const description = normalizeWhitespace(findStringByKeys(parsed, DESCRIPTION_KEYS));

    return {
      title: title || normalizedFallbackTitle,
      description: description || normalizedFallbackDescription
    };
  }

  const plainText = normalizeWhitespace(vlmResult);

  return {
    title: normalizedFallbackTitle,
    description: plainText && !looksLikeJson(plainText) ? plainText : normalizedFallbackDescription
  };
}

function parseVlmJson(value: string | null | undefined): unknown | null {
  const normalized = stripJsonFence(normalizeWhitespace(value));
  if (!normalized || !looksLikeJson(normalized)) {
    return null;
  }

  try {
    const parsed = JSON.parse(normalized);
    if (typeof parsed === 'string') {
      return parseVlmJson(parsed) ?? parsed;
    }

    return parsed;
  } catch {
    return null;
  }
}

function stripJsonFence(value: string) {
  return value.replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/i, '').trim();
}

function looksLikeJson(value: string) {
  return (value.startsWith('{') && value.endsWith('}')) || (value.startsWith('[') && value.endsWith(']'));
}

function findStringByKeys(value: unknown, keys: Set<string>, depth = 0): string {
  if (depth > 8 || value === null || value === undefined) {
    return '';
  }

  if (Array.isArray(value)) {
    for (const item of value) {
      const found = findStringByKeys(item, keys, depth + 1);
      if (found) {
        return found;
      }
    }

    return '';
  }

  if (typeof value !== 'object') {
    return '';
  }

  const entries = Object.entries(value as Record<string, unknown>);
  for (const [key, entryValue] of entries) {
    if (keys.has(key) || keys.has(key.toLowerCase())) {
      const displayValue = getDisplayString(entryValue);
      if (displayValue) {
        return displayValue;
      }
    }
  }

  for (const [, entryValue] of entries) {
    const found = findStringByKeys(entryValue, keys, depth + 1);
    if (found) {
      return found;
    }
  }

  return '';
}

function getDisplayString(value: unknown): string {
  if (typeof value === 'string') {
    return value;
  }

  if (typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }

  if (Array.isArray(value)) {
    return value.map(getDisplayString).filter(Boolean).join(' ');
  }

  if (value && typeof value === 'object') {
    return Object.values(value as Record<string, unknown>).map(getDisplayString).filter(Boolean).join(' ');
  }

  return '';
}

function normalizeWhitespace(value: string | null | undefined) {
  return String(value ?? '').replace(/\s+/g, ' ').trim();
}
