export function freeze<T>(value: T): T {
  if (value && typeof value === 'object' && !Object.isFrozen(value)) {
    Object.freeze(value)
    for (const key of Reflect.ownKeys(value)) {
      freeze((value as Record<PropertyKey, unknown>)[key])
    }
  }
  return value
}

export function snapshot<T>(value: T, seen = new WeakMap<object, unknown>()): T {
  if (!value || typeof value !== 'object') return value
  const existing = seen.get(value as object)
  if (existing) return existing as T
  if (value instanceof RegExp) return new RegExp(value.source, value.flags) as T
  const result = Array.isArray(value) ? [] : {}
  seen.set(value as object, result)
  for (const key of Reflect.ownKeys(value)) {
    ;(result as Record<PropertyKey, unknown>)[key] = snapshot((value as Record<PropertyKey, unknown>)[key], seen)
  }
  return Object.freeze(result) as T
}
