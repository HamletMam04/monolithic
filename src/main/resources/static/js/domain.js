// Domain vocabulary mirrored from the Java enums so the UI speaks the same language:
//   MenuCategory  { MAIN, DRINK, DESSERT }
//   AddOn         { EXTRA_CHEESE, EXTRA_SAUCE, LARGE_SIZE }   (allowed set comes from the API per item)
//   PricingType   { STANDARD, HAPPY_HOUR, LOYALTY, BULK }
//   OrderStatus   { PLACED, PREPARING, READY, SERVED, CANCELLED }
// Business rules are enforced by the server; this file only decides what to show.

// addOns mirrors MainDish / Drink / Dessert.allowedAddOns(). It is only a hint in the "add item"
// form; when ordering, the UI uses each item's allowedAddOns as returned by the API.
export const CATEGORIES = {
  MAIN: { label: 'Main', icon: 'beef', addOns: ['EXTRA_CHEESE', 'EXTRA_SAUCE', 'LARGE_SIZE'] },
  DRINK: { label: 'Drink', icon: 'wine', addOns: ['LARGE_SIZE'] },
  DESSERT: { label: 'Dessert', icon: 'cake-slice', addOns: ['EXTRA_SAUCE', 'LARGE_SIZE'] },
};

export const ADD_ONS = {
  EXTRA_CHEESE: { label: 'Extra cheese' },
  EXTRA_SAUCE: { label: 'Extra sauce' },
  LARGE_SIZE: { label: 'Large' },
};

// Descriptions match the strategies in domain/pricing.
export const PRICING = {
  STANDARD: { label: 'Standard', description: 'No discount' },
  HAPPY_HOUR: { label: 'Happy hour', description: '20% off drinks' },
  LOYALTY: { label: 'Loyalty', description: '10% off the order' },
  BULK: { label: 'Bulk', description: '15% off from 100.00' },
};

export const STATUSES = {
  PLACED: { label: 'Placed', tone: 'info', icon: 'receipt' },
  PREPARING: { label: 'Preparing', tone: 'warning', icon: 'cooking-pot' },
  READY: { label: 'Ready', tone: 'success', icon: 'concierge-bell' },
  SERVED: { label: 'Served', tone: 'neutral', icon: 'circle-check' },
  CANCELLED: { label: 'Cancelled', tone: 'danger', icon: 'circle-x' },
};

export const LIFECYCLE = ['PLACED', 'PREPARING', 'READY', 'SERVED'];

// One entry per lifecycle endpoint. `from` is the State pattern's transition table
// (docs/uml/state-diagram.md): only these statuses accept the action.
export const ACTIONS = [
  { action: 'start-preparing', label: 'Start preparing', icon: 'chef-hat', from: ['PLACED'], primary: true, past: 'is being prepared' },
  { action: 'mark-ready', label: 'Mark ready', icon: 'concierge-bell', from: ['PREPARING'], primary: true, past: 'is ready' },
  { action: 'serve', label: 'Serve', icon: 'hand-platter', from: ['READY'], primary: true, past: 'has been served' },
  { action: 'cancel', label: 'Cancel order', icon: 'ban', from: ['PLACED', 'PREPARING'], danger: true, past: 'has been cancelled' },
];

export const actionsFor = (status) => ACTIONS.filter((a) => a.from.includes(status));

/** Statuses the kitchen still works on (same rule as KitchenDisplayListener). */
export const KITCHEN_STATUSES = ['PLACED', 'PREPARING'];
export const ACTIVE_STATUSES = ['PLACED', 'PREPARING', 'READY'];

const moneyFormat = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
export const money = (value) => moneyFormat.format(Number(value ?? 0));

const timeFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });
export const dateTime = (iso) => (iso ? timeFormat.format(new Date(iso)) : '');

export function timeAgo(iso) {
  if (!iso) return '';
  const seconds = Math.round((Date.now() - new Date(iso).getTime()) / 1000);
  if (seconds < 45) return 'just now';
  const minutes = Math.round(seconds / 60);
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours}h ago`;
  return `${Math.round(hours / 24)}d ago`;
}

export const addOnLabel = (code) => ADD_ONS[code]?.label ?? code;
