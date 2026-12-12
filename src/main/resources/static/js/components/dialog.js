import { h, icon } from '../lib/dom.js';

/**
 * Opens a modal <dialog> around a <form>. `body` is the form's fields; `onSubmit(form, submitBtn)`
 * returns true to close the dialog. The dialog removes itself when closed.
 */
export function openFormDialog({ title, body, submitLabel = 'Save', onSubmit }) {
  const submitBtn = h('button', { type: 'submit', class: 'btn btn-primary' }, h('span', {}, submitLabel));
  const cancelBtn = h('button', { type: 'button', class: 'btn', onClick: () => dialog.close() }, h('span', {}, 'Cancel'));
  const form = h('form', {
    novalidate: true,
    onSubmit: async (e) => {
      e.preventDefault();
      if (await onSubmit(form, submitBtn)) dialog.close();
    },
  },
  h('div', { class: 'dialog-header' },
    h('h2', { class: 'dialog-title' }, title),
    h('button', { type: 'button', class: 'btn btn-ghost btn-sm btn-icon', 'aria-label': 'Close', onClick: () => dialog.close() }, icon('x'))),
  h('div', { class: 'dialog-body' }, body),
  h('div', { class: 'dialog-footer' }, cancelBtn, submitBtn));

  const dialog = h('dialog', { class: 'dialog', onClose: () => dialog.remove() }, form);
  document.body.append(dialog);
  dialog.showModal();
  form.querySelector('input, select')?.focus();
  return dialog;
}
