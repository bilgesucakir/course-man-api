package com.courseman.api.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.courseman.api.support.PostgisTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class ReferenceDataTest extends PostgisTestBase {

    @Autowired
    private JdbcTemplate jdbc;

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }

    // The seed data has the expected number of rows in every reference table.
    @Test
    void seedRowCountsMatch() {
        assertThat(count("select count(*) from city")).isEqualTo(81);
        assertThat(count("select count(*) from district")).isEqualTo(973);
        assertThat(count("select count(*) from neighborhood")).isEqualTo(32_354);
        assertThat(count("select count(*) from branch_category")).isEqualTo(22);
        assertThat(count("select count(*) from branch")).isEqualTo(152);
        assertThat(count("select count(*) from sub_branch")).isEqualTo(116);
        assertThat(count("select count(*) from branch_alias")).isEqualTo(83);
    }

    // V6 filled the centroid of every district (used for distance search).
    @Test
    void everyDistrictHasACentroid() {
        assertThat(count("select count(*) from district where centroid is null")).isZero();
    }

    // V5 removed the Beyzbol5 sub-branch.
    @Test
    void beyzbol5SubBranchIsGone() {
        assertThat(count("select count(*) from sub_branch where slug = 'beyzbol5'")).isZero();
    }

    // Aliases must be stored lowercase (the check constraint and the data agree).
    @Test
    void allAliasesAreLowercase() {
        assertThat(count("select count(*) from branch_alias where alias <> lower(alias)")).isZero();
    }

    // V7 gave every category a type, and all five course types have at least one category.
    @Test
    void everyCategoryHasATypeAndAllFiveTypesAreUsed() {
        assertThat(count("select count(*) from branch_category where type is null")).isZero();
        assertThat(count("select count(distinct type) from branch_category")).isEqualTo(5);
    }

    // The 9 categories that existed before V7 are all sports.
    @Test
    void originalNineCategoriesAreSports() {
        assertThat(count("select count(*) from branch_category where type = 'SPORTS'")).isEqualTo(9);
        assertThat(count("select count(*) from branch_category where slug in ('takim-sporlari', 'raket-sporlari', "
                + "'su-sporlari', 'dovus-sporlari', 'cimnastik-ve-dans', 'atletizm', 'kis-sporlari', "
                + "'fitness-ve-studyo', 'diger') and type = 'SPORTS'")).isEqualTo(9);
    }
}
