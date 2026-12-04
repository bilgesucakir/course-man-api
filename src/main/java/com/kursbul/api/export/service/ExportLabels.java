package com.kursbul.api.export.service;

import com.kursbul.api.entity.application.enums.ApplicantRelationship;
import com.kursbul.api.entity.application.enums.ApplicationStatus;
import com.kursbul.api.entity.common.enums.Gender;
import com.kursbul.api.entity.reference.enums.CourseType;

/** Turkish labels of the enums, for the headers and cells of the files (the files are for the provider, who reads Turkish). */
final class ExportLabels {

    private ExportLabels() {
    }

    static String status(String status) {
        return switch (status) {
            case "SUBMITTED" -> "Gönderildi";
            case "IN_REVIEW" -> "İncelemede";
            case "TRYOUT_PENDING" -> "Denemeye davetli";
            case "ACCEPTED" -> "Kabul edildi";
            case "REJECTED" -> "Reddedildi";
            case "WITHDRAWN" -> "Geri çekildi";
            case "LEFT" -> "Ayrıldı";
            case "REMOVED" -> "Çıkarıldı";
            case "COURSE_DELETED" -> "Kurs silindi";
            default -> status;
        };
    }

    static String status(ApplicationStatus status) {
        return status(status.name());
    }

    static String gender(Gender gender) {
        return gender == Gender.MALE ? "Erkek" : "Kadın";
    }

    static String relationship(ApplicantRelationship r) {
        return switch (r) {
            case SELF -> "Kendisi";
            case CHILD -> "Çocuğu";
            case OTHER -> "Diğer";
        };
    }

    static String rejectionReason(String reason) {
        return switch (reason) {
            case "DID_NOT_ATTEND_TRYOUT" -> "Denemeye katılmadı";
            case "AGE_NOT_SUITABLE" -> "Yaş / sınıf uygun değil";
            case "TRYOUT_RESULT" -> "Deneme sonucu";
            case "COURSE_FULL" -> "Kurs dolu";
            case "OTHER" -> "Diğer";
            case "NONE" -> "Neden belirtilmedi";
            default -> reason;
        };
    }

    static String courseType(CourseType type) {
        return switch (type) {
            case SPORTS -> "Spor";
            case ART -> "Sanat";
            case MUSIC -> "Müzik";
            case CRAFTS_HOBBIES -> "El İşi ve Hobi";
            case EDUCATION -> "Eğitim";
        };
    }

    static String grade(int grade) {
        return grade >= 13 ? "Üniversite" : grade + ". sınıf";
    }

    static String dayOfWeek(int isoDay) {
        return switch (isoDay) {
            case 1 -> "Pazartesi";
            case 2 -> "Salı";
            case 3 -> "Çarşamba";
            case 4 -> "Perşembe";
            case 5 -> "Cuma";
            case 6 -> "Cumartesi";
            default -> "Pazar";
        };
    }

    /** What a hidden count looks like in a file (the minimum group size is 5, doc 22). */
    static final String HIDDEN = "<5";
}
