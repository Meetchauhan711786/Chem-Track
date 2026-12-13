package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "invoice_sequences")
public class InvoiceSequence {

    @Id
    @Column(name = "seq_year")
    private Integer seqYear;

    @Column(name = "next_number", nullable = false)
    private Long nextNumber = 1L;

    public Integer getSeqYear() { return seqYear; }
    public void setSeqYear(Integer seqYear) { this.seqYear = seqYear; }

    public Long getNextNumber() { return nextNumber; }
    public void setNextNumber(Long nextNumber) { this.nextNumber = nextNumber; }
}
