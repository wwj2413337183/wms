import request from '@/utils/request'

//查询供应商列表
export function selectSupplierList(query) {
    return request({
        url: '/wms/supplier/selectSupplierList',
        method: 'get',
        params: query
    })
}

//根据供应商ID查询供应商信息
export function selectSupplierBySupplierId(supplierId) {
    return request({
        url: '/wms/supplier/selectSupplierBySupplierId/' + supplierId,
        method: 'get'
    })
}

//新增供应商
export function insertSupplier(data) {
    return request({
        url: '/wms/supplier/insertSupplier',
        method: 'post',
        data: data
    })
}

//修改供应商
export function updateSupplier(data) {
    return request({
        url: '/wms/supplier/updateSupplier',
        method: 'put',
        data: data
    })
}

//删除供应商
export function deleteSupplierBySupplierIds(supplierIds) {
    return request({
        url: '/wms/supplier/deleteSupplierBySupplierIds/' + supplierIds,
        method: 'delete'
    })
}

//导出供应商Excel表
export function exportSupplier(query) {
    return request({
        url: '/wms/supplier/export',
        method: 'get',
        params: query,
        responseType: 'blob'
    })
}