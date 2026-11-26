import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, vi } from 'vitest'

// 1. 每个测试用例执行完毕后自动清理挂载的 DOM，防止用例间状态污染
afterEach(() => {
  cleanup()
})

// 2. 可选：Mock 浏览器缺失的原生 API（如使用 Ant Design 等组件库时强烈建议保留）
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: vi.fn().mockImplementation((query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: vi.fn(), // 兼容旧版 API
    removeListener: vi.fn(),
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
    dispatchEvent: vi.fn(),
  })),
})

// 3. 可选：Mock ResizeObserver（jsdom 默认未实现，图表或响应式布局组件测试常需用到）
class MockResizeObserver {
  observe = vi.fn()
  unobserve = vi.fn()
  disconnect = vi.fn()
}
window.ResizeObserver = MockResizeObserver