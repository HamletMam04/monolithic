// Menu: browse (category + available-only filters), add items (UC-1), toggle availability (UC-2).
import { h, icon, mount } from '../lib/dom.js';
import { api } from '../api.js';
import { CATEGORIES, addOnLabel, money } from '../domain.js';
import {
  button, card, categoryBadge, emptyState, errorAlert, pageHeader, segmented, skeletonRows, switchControl, withLoading,
} from '../components/ui.js';
import { openFormDialog } from '../components/dialog.js';

export function render(container, ctx) {
  const state = { items: [], category: 'ALL', availableOnly: false, search: '' };

  const addBtn = button('Add item', { variant: 'primary', iconName: 'plus', onClick: openAddDialog });
  const toolbar = h('div', { class: 'toolbar' });
  const tableHost = h('div', {}, skeletonRows(8));

  mount(container,
    pageHeader('Menu', 'Dishes, drinks and desserts. Unavailable items cannot be ordered.', [addBtn]),
    toolbar,
    card({ flush: true, body: tableHost }));

  const searchInput = h('input', {
    class: 'input', type: 'search', placeholder: 'Search by name', 'aria-label': 'Search menu',
    onInput: (e) => { state.search = e.target.value.trim().toLowerCase(); renderTable(); },
  });

  function renderToolbar() {
    const counts = Object.fromEntries(Object.keys(CATEGORIES).map((c) => [c, state.items.filter((i) => i.category === c).length]));
    const availableToggle = switchControl({
      checked: state.availableOnly,
      label: 'Available only',
      onToggle: () => { state.availableOnly = !state.availableOnly; load(); },
    });
    mount(toolbar,
      segmented([
        { value: 'ALL', label: 'All', count: state.items.length },
        ...Object.entries(CATEGORIES).map(([value, meta]) => ({ value, label: meta.label, iconName: meta.icon, count: counts[value] })),
      ], state.category, (v) => { state.category = v; renderToolbar(); renderTable(); }, 'Category'),
      h('label', { class: 'toggle-label' }, availableToggle, h('span', {}, 'Available only')),
      h('div', { class: 'spacer' }),
      h('div', { class: 'input-with-icon', style: { width: '240px' } }, icon('search'), searchInput));
  }

  function visibleItems() {
    return state.items.filter((i) => (state.category === 'ALL' || i.category === state.category)
      && (!state.search || i.name.toLowerCase().includes(state.search)));
  }

  function renderTable() {
    const items = visibleItems();
    if (!items.length) {
      mount(tableHost, emptyState({
        iconName: 'utensils-crossed',
        title: state.items.length ? 'No items match the filters' : 'No menu items',
        text: state.items.length ? 'Try another category or clear the search.' : 'Add the first item to the menu.',
      }));
      return;
    }
    mount(tableHost, h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
      h('thead', {}, h('tr', {},
        h('th', {}, 'Item'), h('th', {}, 'Category'), h('th', {}, 'Allowed add-ons'),
        h('th', { class: 'right' }, 'Price'), h('th', { class: 'right' }, 'Available'))),
      h('tbody', {}, items.map(row)))));
  }

  function row(item) {
    const status = h('span', { class: 'cell-sub', style: { color: item.available ? '' : 'var(--danger)' } },
      item.available ? `#${item.id}` : `#${item.id} · unavailable`);
    const toggle = switchControl({
      checked: item.available,
      label: `${item.name} available`,
      onToggle: async (el) => {
        const updated = await withLoading(el, () => api.setAvailability(item.id, !item.available), {
          success: (u) => [`${u.name} is now ${u.available ? 'available' : 'unavailable'}`],
        });
        if (!updated || !ctx.alive()) return;
        if (state.availableOnly && !updated.available) {
          state.items = state.items.filter((i) => i.id !== updated.id);
        } else {
          state.items = state.items.map((i) => (i.id === updated.id ? updated : i));
        }
        renderToolbar();
        renderTable();
      },
    });
    return h('tr', { style: { opacity: item.available ? 1 : 0.6 } },
      h('td', {}, h('div', { class: 'cell-title' }, item.name), status),
      h('td', {}, categoryBadge(item.category)),
      h('td', {}, h('div', { class: 'chips' }, item.allowedAddOns.length
        ? item.allowedAddOns.map((a) => h('span', { class: 'badge outline' }, addOnLabel(a)))
        : h('span', { class: 'faint' }, 'None'))),
      h('td', { class: 'right num cell-title' }, money(item.price)),
      h('td', { class: 'right' }, toggle));
  }

  async function load() {
    renderToolbar();
    mount(tableHost, skeletonRows(8));
    try {
      const items = await api.listMenu({ availableOnly: state.availableOnly });
      if (!ctx.alive()) return;
      state.items = items;
      renderToolbar();
      renderTable();
    } catch (err) {
      if (ctx.alive()) mount(tableHost, h('div', { class: 'card-body' }, errorAlert(err, load)));
    }
  }

  function openAddDialog() {
    const errorSlot = h('div');
    const name = h('input', { class: 'input', name: 'name', maxLength: 100, placeholder: 'e.g. Mojito', autocomplete: 'off' });
    const category = h('select', { class: 'select', name: 'category' },
      Object.entries(CATEGORIES).map(([value, meta]) => h('option', { value }, meta.label)));
    const price = h('input', { class: 'input num', name: 'price', type: 'number', step: '0.01', min: '0.01', placeholder: '0.00', inputMode: 'decimal' });
    const addOnHint = h('div', { class: 'field-hint' });
    const updateHint = () => {
      const allowed = CATEGORIES[category.value].addOns.map((a) => addOnLabel(a).toLowerCase()).join(', ');
      addOnHint.textContent = `Allowed add-ons for this category: ${allowed}.`;
    };
    category.addEventListener('change', updateHint);
    updateHint();

    openFormDialog({
      title: 'Add menu item',
      submitLabel: 'Add item',
      body: [
        errorSlot,
        h('label', { class: 'field' }, h('span', { class: 'field-label' }, 'Name'), name),
        h('div', { class: 'form-grid' },
          h('label', { class: 'field' }, h('span', { class: 'field-label' }, 'Category'), category),
          h('label', { class: 'field' }, h('span', { class: 'field-label' }, 'Price'), price)),
        addOnHint,
      ],
      onSubmit: async (form, submitBtn) => {
        errorSlot.replaceChildren();
        let failure;
        const created = await withLoading(submitBtn, async () => {
          try {
            // Values go to the server as typed; its validation is the source of truth.
            return await api.addMenuItem({
              name: name.value,
              category: category.value,
              price: price.value === '' ? null : Number(price.value),
            });
          } catch (err) {
            failure = err;
            throw err;
          }
        }, { success: (item) => [`${item.name} added`, `${CATEGORIES[item.category].label} · ${money(item.price)}`] });
        if (failure) {
          errorSlot.replaceChildren(errorAlert(failure));
          return false;
        }
        if (created && ctx.alive()) load();
        return Boolean(created);
      },
    });
  }

  load();
  return () => document.querySelectorAll('dialog.dialog').forEach((d) => d.close());
}
