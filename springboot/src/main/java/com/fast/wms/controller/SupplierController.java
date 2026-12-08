package com.fast.wms.controller;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Supplier;
import com.fast.wms.service.ISupplierService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * 供应商相关
 */
@RestController
@RequestMapping("/wms/supplier")
public class SupplierController extends BaseController {
    @Resource
    private ISupplierService supplierService;

    /**
     * 查询供应商列表
     */
    @GetMapping("/selectSupplierList")
    public TableDataInfo selectSupplierList(Supplier supplier) {
        Page<Supplier> page = startPage();
        page = supplierService.selectSupplierList(page, supplier);
        return getDataTable(page);
    }

    /**
     * 根据供应商ID查询供应商信息
     */
    @GetMapping("/selectSupplierBySupplierId/{supplierId}")
    public AjaxResult selectSupplierBySupplierId(@PathVariable Long supplierId) {
        return success(supplierService.selectSupplierBySupplierId(supplierId));
    }

    /**
     * 新增供应商
     */
    @PostMapping("/insertSupplier")
    public AjaxResult insertSupplier(@RequestBody Supplier supplier) {
        return toAjax(supplierService.insertSupplier(supplier));
    }

    /**
     * 修改供应商
     */
    @PutMapping("/updateSupplier")
    public AjaxResult updateSupplier(@RequestBody Supplier supplier) {
        return toAjax(supplierService.updateSupplier(supplier));
    }

    /**
     * 删除供应商
     */
    @DeleteMapping("/deleteSupplierBySupplierIds/{supplierIds}")
    public AjaxResult deleteSupplierBySupplierIds(@PathVariable Long[] supplierIds) {
        return toAjax(supplierService.deleteSupplierBySupplierIds(supplierIds));
    }

    /**
     * 导出供应商Excel表
     */
    @GetMapping("/export")
    public void export(Supplier supplier, HttpServletResponse response) throws IOException {
        // 根据条件查询全部数据(不分页)
        List<Supplier> list = supplierService.selectSupplierList(supplier);

        // 设置响应头, 以及指定文件名称
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("供应商数据", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        EasyExcel.write(response.getOutputStream(), Supplier.class).sheet("供应商").doWrite(list);
    }

    /**
     * 下载导入模板
     */
    @GetMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response) throws IOException {
        //设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("供应商导入模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        //构造一条示例数据
        Supplier demo = new Supplier();
        demo.setSupplierCode("SUP011");
        demo.setSupplierName("示例供应商有限公司");
        demo.setContact("张三");
        demo.setPhone("13699996666");
        demo.setAddress("xx省xx市xx区xx路xx号");
        demo.setStatus(1);
        demo.setRemark("示例备注");
        //把示例数据写入到模板文件中
        EasyExcel.write(response.getOutputStream(), Supplier.class)
                .sheet("供应商").doWrite(Collections.singletonList(demo));
    }

    /**
     * 导入供应商Excel
     */
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file) throws IOException {
        // 判断是否上传了文件
        if (file == null || file.isEmpty()) {
            return error("上传文件不能为空");
        }

        // EasyExcel同步
        List<Supplier> list = EasyExcel.read(file.getInputStream()).head(Supplier.class).sheet().doReadSync();

        return supplierService.importSupplier(list);
    }

}