package com.courseman.api.entity.reference;

import com.courseman.api.entity.common.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Search alias: an everyday word people type that differs from the branch name, e.g. "jimnastik" for Cimnastik
 * (doc 12, section 5). Stored lowercase. {@code subBranch} is set when the alias is really for a sub-branch.
 */
@Entity
@Table(name = "branch_alias")
public class BranchAliasEntity extends AbstractEntity<Integer> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private BranchEntity branch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sub_branch_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SubBranchEntity subBranch;

    @Column(name = "alias", nullable = false, length = 100)
    private String alias;

    @Override
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public BranchEntity getBranch() {
        return branch;
    }

    public void setBranch(BranchEntity branch) {
        this.branch = branch;
    }

    public SubBranchEntity getSubBranch() {
        return subBranch;
    }

    public void setSubBranch(SubBranchEntity subBranch) {
        this.subBranch = subBranch;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }
}
