import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  headers: { 'Content-Type': 'application/json' }
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('examease_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status
    const url = error.config?.url || ''
    if (status === 401 && !url.includes('/auth/')) {
      localStorage.removeItem('examease_token')
      localStorage.removeItem('examease_user')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

export function apiError(error) {
  if (error?.response?.data?.message) return error.response.data.message
  const status = error?.response?.status
  // The Vite dev proxy replies 500 with an empty body when Spring Boot is down.
  if (error?.message === 'Network Error' || (status >= 500 && !error?.response?.data)) {
    return 'Cannot reach the ExamEase server. Is the Spring Boot backend running on port 8080?'
  }
  return error?.message || 'Something went wrong. Please try again.'
}

export async function downloadPdf(path, filename) {
  const response = await api.get(path, { responseType: 'blob' })
  const url = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.URL.revokeObjectURL(url)
}

export default api
