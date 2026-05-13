package com.re.session14_bai3.service;

// Phan 2 - Trien khai: Flash Sale Service voi Pessimistic Write Lock
// Giai phap: SELECT ... FOR UPDATE de khoa dong, ngan ban lo tuyet doi

import com.re.session14_bai3.entity.Order;
import com.re.session14_bai3.entity.Product;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.LockMode;
import org.hibernate.PessimisticLockException;
import org.hibernate.exception.LockAcquisitionException;

public class FlashSaleService {

    /**
     * Xu ly nghiep vu "Chot don Flash Sale" an toan voi Pessimistic Lock.
     *
     * @param productId  ID san pham Flash Sale
     * @param customerId ID khach hang dat mua
     * @param quantity   So luong muon mua
     * @return Thong bao ket qua than thien gui ve phia khach hang
     */
    public String placeFlashSaleOrder(Long productId, Long customerId, int quantity) {
        Session session = HibernateUtils.getSessionFactory().openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            // BUOC 1: Doc va KHOA dong san pham bang Pessimistic Write Lock
            // Hibernate sinh ra: SELECT * FROM products WHERE id=? FOR UPDATE
            // Moi thread khac goi lenh nay se bi CHAN tai day cho den khi
            // transaction hien tai ket thuc (commit hoac rollback).
            Product product = session.get(
                    Product.class,
                    productId,
                    LockMode.PESSIMISTIC_WRITE   // <-- Cam chot chong ban lo
            );

            // BUOC 2: Bep du lieu - san pham co ton tai khong?
            if (product == null) {
                throw new Exception("San pham khong ton tai! (ID: " + productId + ")");
            }

            // BUOC 3: Kiem tra ton kho SAU KHI da giu khoa
            // Luc nay gia tri stock la chinh xac 100%, khong thread nao
            // co the doc hay sua no cho den khi ta commit.
            if (product.getStock() < quantity) {
                throw new Exception("Het hang! San pham chi con "
                        + product.getStock() + " chiec trong kho.");
            }

            // BUOC 4: Tru kho
            product.setStock(product.getStock() - quantity);
            session.update(product);

            // BUOC 5: Tao don hang moi
            Order order = new Order();
            order.setCustomerId(customerId);
            order.setProductId(productId);
            order.setQuantity(quantity);
            order.setStatus("CONFIRMED");
            order.setCreatedAt(new java.util.Date());
            session.persist(order);

            // BUOC 6: Commit - giai phong khoa, thread tiep theo moi duoc chay
            transaction.commit();

            return "Dat hang thanh cong! Ma don hang: #" + order.getId()
                    + " | Con lai trong kho: " + product.getStock() + " chiec.";

        } catch (PessimisticLockException | LockAcquisitionException e) {
            // Truong hop: DB timeout khi cho giu khoa qua lau
            // (nhieu thread dang tranh chap cung luc)
            rollbackSafely(transaction);
            return "He thong dang ban, vui long thu lai sau!";

        } catch (Exception e) {
            rollbackSafely(transaction);

            // Phan biet thong bao: het hang vs loi he thong
            String message = e.getMessage();
            if (message != null && (message.contains("Het hang")
                    || message.contains("khong ton tai"))) {
                // Loi nghiep vu - tra nguyen van ve phia nguoi dung
                return message;
            }
            // Loi ky thuat khong luong truoc - an chi tiet, hien thong bao chung
            System.err.println("[ERROR] Flash sale exception: " + message);
            return "He thong dang ban, vui long thu lai sau!";

        } finally {
            if (session != null && session.isOpen()) {
                session.close();
            }
        }
    }

    // Helper: rollback an toan, khong nem them exception
    private void rollbackSafely(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            try {
                transaction.rollback();
            } catch (Exception rollbackEx) {
                System.err.println("[WARN] Rollback that bai: " + rollbackEx.getMessage());
            }
        }
    }
}