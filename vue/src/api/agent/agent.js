import request from '@/utils/request'

//Agent服务探活(验证 FastAPI 后端是否已启动)
export function ping() {
  return request({
    baseURL: '/agent', //覆盖实例默认的 /base, 使请求命中 vite 代理的 /agent 规则(转发到 localhost:8000)
    url: '/', //FastAPI 根路径接口, 拼接后实际请求 /agent/ -> http://localhost:8000/
    method: 'get',
    headers: {
      isToken: false //公开接口, 不需要token
    }
  })
}
