package com.courseman.api.db;

import static org.assertj.core.api.Assertions.assertThat;

import com.courseman.api.entity.account.AccountEntity;
import com.courseman.api.entity.account.enums.AccountStatus;
import com.courseman.api.entity.account.enums.AccountType;
import com.courseman.api.entity.reference.BranchEntity;
import com.courseman.api.entity.reference.CityEntity;
import com.courseman.api.entity.reference.DistrictEntity;
import com.courseman.api.repository.account.AccountRepository;
import com.courseman.api.repository.reference.BranchRepository;
import com.courseman.api.repository.reference.CityRepository;
import com.courseman.api.repository.reference.DistrictRepository;
import com.courseman.api.support.PostgisTestBase;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

// Transactional: the branch category is lazy, and writes are rolled back after each test.
@Transactional
class RepositoryLookupTest extends PostgisTestBase {

    @Autowired
    private BranchRepository branches;
    @Autowired
    private CityRepository cities;
    @Autowired
    private DistrictRepository districts;
    @Autowired
    private AccountRepository accounts;

    // A seeded branch is found by slug and its category is reachable.
    @Test
    void findsBranchBySlugWithCategory() {
        BranchEntity futbol = branches.findBySlug("futbol").orElseThrow();

        assertThat(futbol.getNameEn()).isEqualTo("Football");
        assertThat(futbol.getCategory().getSlug()).isEqualTo("takim-sporlari");
    }

    // A district is found through its city slug and its own slug (Kadikoy exists in several cities).
    @Test
    void findsDistrictByCityAndSlug() {
        CityEntity istanbul = cities.findBySlug("istanbul").orElseThrow();

        DistrictEntity kadikoy = districts.findByCity_IdAndSlug(istanbul.getId(), "kadikoy").orElseThrow();

        assertThat(kadikoy.getSlug()).isEqualTo("kadikoy");
    }

    // A saved account can be found by email and existsByEmail reflects it.
    @Test
    void savesAndFindsAccountByEmail() {
        String email = "test.user@example.com";
        assertThat(accounts.existsByEmail(email)).isFalse();

        AccountEntity account = new AccountEntity();
        account.setAccountType(AccountType.USER);
        account.setEmail(email);
        account.setFirstName("Test");
        account.setLastName("User");
        account.setBirthDate(LocalDate.of(1990, 1, 1));
        account.setStatus(AccountStatus.ACTIVE);
        accounts.saveAndFlush(account);

        assertThat(accounts.existsByEmail(email)).isTrue();
        assertThat(accounts.findByEmail(email)).isPresent();
        // email is citext, so the lookup ignores case
        assertThat(accounts.findByEmail("TEST.USER@EXAMPLE.COM")).isPresent();
    }
}
