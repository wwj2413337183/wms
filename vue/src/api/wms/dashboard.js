import request from '@/utils/request'

//首页看板统计数据(库存概况/出入库概况/待办单据)
export function selectDashboardStats() {
    return request({
        url: '/wms/dashboard/selectDashboardStats',
        method: 'get'
    })
}