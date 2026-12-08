package com.fast.wms.utils;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.converters.WriteConverterContext;
import com.alibaba.excel.metadata.data.WriteCellData;

/**
 * excel状态列转换器
 * 作用: 把数据库中的状态参数(0停用 1启用)导出时转换为对应的中文
 */
public class ExcelStatusConverter implements Converter<Integer> {

    @Override
    public WriteCellData<?> convertToExcelData(WriteConverterContext<Integer> context) {

        // context是EasyExcel包中传入的上下文包, 里面装的就是当前要写的那个值的信息
        // getValue()就是拿实体中的status字段值(0或者1)
        Integer status = context.getValue();

        //如果是1就是启用
        if (status != null && status == 1) {
            return new WriteCellData<>("启用");
        }
        //否则就是停用
        return new WriteCellData<>("停用");

    }

}