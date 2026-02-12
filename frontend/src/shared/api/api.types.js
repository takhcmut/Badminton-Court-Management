/**
 * @template T
 * @typedef {Object} ApiResponse
 * @property {boolean} success
 * @property {T} data
 * @property {string=} message
 */

/**
 * @template T
 * @typedef {Object} PageResponse
 * @property {T[]} items
 * @property {number} total
 * @property {number} page
 * @property {number} limit
 */

export {};
