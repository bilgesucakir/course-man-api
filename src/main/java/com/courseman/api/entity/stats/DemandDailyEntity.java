package com.courseman.api.entity.stats;

import com.courseman.api.entity.common.AbstractEntity;
import com.courseman.api.entity.course.enums.CourseGender;
import com.courseman.api.entity.reference.BranchEntity;
import com.courseman.api.entity.reference.CityEntity;
import com.courseman.api.entity.reference.DistrictEntity;
import com.courseman.api.entity.stats.enums.AgeBand;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Nightly summary of {@code search_log}, kept long-term; contains no personal data (doc 12, section 13).
 * <p>Unique on {@code (day, city_id, district_id, branch_id, age_band, gender, used_disability_filter)} with
 * {@code NULLS NOT DISTINCT}, so null districts / branches do not create duplicates. The surrogate {@code id}
 * is only there because JPA needs an identifier; the unique constraint is the natural key.
 */
@Entity
@Table(name = "demand_daily")
public class DemandDailyEntity extends AbstractEntity<Long> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "day", nullable = false)
    private LocalDate day;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id", nullable = false)
    private CityEntity city;

    /** Null = search without a district (for example city-wide). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "district_id")
    private DistrictEntity district;

    /** Null = no branch filter. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private BranchEntity branch;

    @Enumerated(EnumType.STRING)
    @Column(name = "age_band", length = 30)
    private AgeBand ageBand;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 30)
    private CourseGender gender;

    @Column(name = "used_disability_filter", nullable = false)
    private Boolean usedDisabilityFilter;

    @Column(name = "search_count", nullable = false)
    private Integer searchCount;

    @Column(name = "zero_result_count", nullable = false)
    private Integer zeroResultCount;

    @Column(name = "avg_result_count", precision = 6, scale = 2)
    private BigDecimal avgResultCount;

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public CityEntity getCity() {
        return city;
    }

    public void setCity(CityEntity city) {
        this.city = city;
    }

    public DistrictEntity getDistrict() {
        return district;
    }

    public void setDistrict(DistrictEntity district) {
        this.district = district;
    }

    public BranchEntity getBranch() {
        return branch;
    }

    public void setBranch(BranchEntity branch) {
        this.branch = branch;
    }

    public AgeBand getAgeBand() {
        return ageBand;
    }

    public void setAgeBand(AgeBand ageBand) {
        this.ageBand = ageBand;
    }

    public CourseGender getGender() {
        return gender;
    }

    public void setGender(CourseGender gender) {
        this.gender = gender;
    }

    public Boolean getUsedDisabilityFilter() {
        return usedDisabilityFilter;
    }

    public void setUsedDisabilityFilter(Boolean usedDisabilityFilter) {
        this.usedDisabilityFilter = usedDisabilityFilter;
    }

    public Integer getSearchCount() {
        return searchCount;
    }

    public void setSearchCount(Integer searchCount) {
        this.searchCount = searchCount;
    }

    public Integer getZeroResultCount() {
        return zeroResultCount;
    }

    public void setZeroResultCount(Integer zeroResultCount) {
        this.zeroResultCount = zeroResultCount;
    }

    public BigDecimal getAvgResultCount() {
        return avgResultCount;
    }

    public void setAvgResultCount(BigDecimal avgResultCount) {
        this.avgResultCount = avgResultCount;
    }
}
