package com.re.session14_bai3.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "stock")
    private int stock;

    // @Version
    // Bat comment neu muon chuyen sang Optimistic Lock.
    // Hibernate tu dong them cot "version" vao bang,
    // nem OptimisticLockException neu 2 thread cung sua 1 dong.
    // private int version;

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}

