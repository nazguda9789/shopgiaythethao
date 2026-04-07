package com.web.repository;

import com.web.entity.InvoiceDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface InvoiceDetailRepository extends JpaRepository<InvoiceDetail, Long> {

    @Query(value = "SELECT * FROM invoice_detail WHERE id_product_detail = ?1 LIMIT 1", nativeQuery = true)
    InvoiceDetail findByDetail(Long detailId);

    @Query(value = "SELECT ivd.* FROM invoice_detail ivd inner join product_detail p on p.id = ivd.id_product_detail where p.product_id = 2", nativeQuery = true)
    InvoiceDetail findByProduct(Long id);

    @Query("select i from InvoiceDetail i where i.idInvoice = ?1")
    List<InvoiceDetail> findByInvoiceId(Long id);

    @Query("select i from InvoiceDetail i where i.idInvoice in ?1")
    List<InvoiceDetail> findAllByInvoiceId(List<Long> idInvoices);

    @Query(value = "SELECT count(ivd.id) FROM invoice_detail ivd inner join product_detail p on p.id = ivd.id_product_detail where p.product_id = ?1", nativeQuery = true)
    Long countByProduct(Long prorductId);

    List<InvoiceDetail> findByIdInvoice(Long invoiceId);
}
