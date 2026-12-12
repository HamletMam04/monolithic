// REST client for the Restaurant Order Manager API. Same origin as the UI, so no base URL,
// no CORS and no credentials. Every failure is thrown as an ApiError carrying the server's
// ErrorResponse { timestamp, status, error, message, path }.

export class ApiError extends Error {
  constructor({ status, error, message, path }) {
    super(message || error || 'Request failed');
    this.status = status;
    this.error = error;
    this.path = path;
  }

  /** e.g. "409 Conflict" */
  get title() {
    return this.status ? `${this.status} ${this.error || ''}`.trim() : this.error || 'Network error';
  }
}

async function request(method, path, body) {
  let response;
  try {
    response = await fetch(path, {
      method,
      headers: body === undefined ? { Accept: 'application/json' }
        : { Accept: 'application/json', 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError({ status: 0, error: 'Network error', message: 'Cannot reach the server. Is the app running?', path });
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    // The API always answers errors with ErrorResponse; fall back to the HTTP status otherwise.
    throw new ApiError({
      status: response.status,
      error: data?.error || response.statusText,
      message: data?.message || `Request failed with status ${response.status}`,
      path: data?.path || path,
    });
  }
  return data;
}

const query = (params) => {
  const usp = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) if (v !== undefined && v !== null && v !== '') usp.set(k, v);
  const s = usp.toString();
  return s ? `?${s}` : '';
};

export const api = {
  // Menu (UC-1, UC-2, UC-3)
  listMenu: ({ availableOnly = false } = {}) => request('GET', `/api/menu${query({ availableOnly })}`),
  addMenuItem: ({ name, category, price }) => request('POST', '/api/menu', { name, category, price }),
  setAvailability: (id, available) => request('PATCH', `/api/menu/${id}/availability`, { available }),

  // Orders (UC-4 ... UC-8)
  placeOrder: (order) => request('POST', '/api/orders', order),
  listOrders: ({ status } = {}) => request('GET', `/api/orders${query({ status })}`),
  getOrder: (id) => request('GET', `/api/orders/${id}`),
  notifications: (id) => request('GET', `/api/orders/${id}/notifications`),
  transition: (id, action) => request('POST', `/api/orders/${id}/${action}`),
};
