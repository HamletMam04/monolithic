// Tiny DOM builder. Text is always inserted as text nodes (never innerHTML), so names typed by
// users (customer names, menu items) cannot inject markup.

/**
 * h('button', { class: 'btn', onClick: fn, disabled: true }, 'Label', childNode)
 * - `on*` props become event listeners
 * - `class` / `style` / `dataset` / `aria-*` handled; `false`/`null` props are skipped
 * - children may be strings, numbers, nodes, arrays, or null/false (skipped)
 */
export function h(tag, props = {}, ...children) {
  const el = document.createElement(tag);
  for (const [key, value] of Object.entries(props || {})) {
    if (value === null || value === undefined || value === false) continue;
    if (key.startsWith('on') && typeof value === 'function') {
      el.addEventListener(key.slice(2).toLowerCase(), value);
    } else if (key === 'class') {
      el.className = Array.isArray(value) ? value.filter(Boolean).join(' ') : value;
    } else if (key === 'style' && typeof value === 'object') {
      Object.assign(el.style, value);
    } else if (key === 'dataset') {
      Object.assign(el.dataset, value);
    } else if (key in el && typeof el[key] !== 'function' && !key.includes('-')) {
      el[key] = value;
    } else {
      el.setAttribute(key, value === true ? '' : String(value));
    }
  }
  append(el, children);
  return el;
}

export function append(parent, children) {
  for (const child of [children].flat(Infinity)) {
    if (child === null || child === undefined || child === false) continue;
    parent.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
  return parent;
}

/** Replaces all children of `el`. */
export function mount(el, ...children) {
  el.replaceChildren();
  return append(el, children);
}

const SVG_NS = 'http://www.w3.org/2000/svg';

function toPascal(name) {
  return name.replace(/(^|-)([a-z0-9])/g, (_, __, c) => c.toUpperCase());
}

/** Lucide icon as an inline SVG element, e.g. icon('chef-hat'). */
export function icon(name, { size = 16, strokeWidth = 1.75 } = {}) {
  const node = window.lucide?.icons?.[toPascal(name)];
  const svg = document.createElementNS(SVG_NS, 'svg');
  const attrs = {
    xmlns: SVG_NS, width: size, height: size, viewBox: '0 0 24 24', fill: 'none',
    stroke: 'currentColor', 'stroke-width': strokeWidth, 'stroke-linecap': 'round',
    'stroke-linejoin': 'round', class: `lucide lucide-${name}`, 'aria-hidden': 'true',
  };
  for (const [k, v] of Object.entries(attrs)) svg.setAttribute(k, v);
  // Lucide 0.468 icon data: ['svg', svgAttrs, [[tag, attrs], ...]]
  const children = node?.[0] === 'svg' ? node[2] : node;
  for (const [tag, childAttrs] of children || []) {
    const child = document.createElementNS(SVG_NS, tag);
    for (const [k, v] of Object.entries(childAttrs)) child.setAttribute(k, v);
    svg.append(child);
  }
  return svg;
}
