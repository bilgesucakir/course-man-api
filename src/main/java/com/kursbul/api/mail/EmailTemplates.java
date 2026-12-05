package com.kursbul.api.mail;

import com.kursbul.api.entity.account.enums.OneTimeCodePurpose;
import com.kursbul.api.entity.provider.enums.ProviderMemberRole;

/** Plain-text emails, Turkish first and English below, in one message (the account has no language setting yet). */
public final class EmailTemplates {

    private EmailTemplates() {
    }

    public static String subject(OneTimeCodePurpose purpose) {
        return switch (purpose) {
            case VERIFY_EMAIL -> "Kursbul e-posta doğrulama kodu / Email verification code";
            case RESET_PASSWORD -> "Kursbul şifre sıfırlama kodu / Password reset code";
            case DELETE_ACCOUNT -> "Kursbul hesap silme kodu / Account deletion code";
            case DELETE_PROVIDER -> "Kursbul sağlayıcı silme kodu / Provider deletion code";
        };
    }

    public static String body(OneTimeCodePurpose purpose, String code) {
        String tr = switch (purpose) {
            case VERIFY_EMAIL -> "E-posta adresinizi doğrulamak için kodunuz: " + code
                    + "\nKod 15 dakika geçerlidir. Bu işlemi siz başlatmadıysanız bu e-postayı yok sayabilirsiniz.";
            case RESET_PASSWORD -> "Şifrenizi sıfırlamak için kodunuz: " + code
                    + "\nKod 15 dakika geçerlidir. Bu isteği siz yapmadıysanız bu e-postayı yok sayın; şifreniz değişmez.";
            case DELETE_PROVIDER -> "Sağlayıcı sayfanızı silmeyi onaylamak için kodunuz: " + code
                    + "\nKod 15 dakika geçerlidir. Silme geri alınamaz: sayfa, konumlar ve kurslar silinir. Bu isteği siz yapmadıysanız kodu kimseyle paylaşmayın.";
            case DELETE_ACCOUNT -> "Hesabınızı silmeyi onaylamak için kodunuz: " + code
                    + "\nKod 15 dakika geçerlidir. Hesap silme geri alınamaz. Bu isteği siz yapmadıysanız kodu kimseyle paylaşmayın.";
        };
        String en = switch (purpose) {
            case VERIFY_EMAIL -> "Your code to verify your email address: " + code
                    + "\nThe code is valid for 15 minutes. If you did not start this, you can ignore this email.";
            case RESET_PASSWORD -> "Your code to reset your password: " + code
                    + "\nThe code is valid for 15 minutes. If you did not ask for this, ignore this email; your password stays the same.";
            case DELETE_PROVIDER -> "Your code to confirm deleting your provider: " + code
                    + "\nThe code is valid for 15 minutes. Deleting cannot be undone: the page, locations and courses are deleted. If you did not ask for this, do not share the code.";
            case DELETE_ACCOUNT -> "Your code to confirm deleting your account: " + code
                    + "\nThe code is valid for 15 minutes. Deleting an account cannot be undone. If you did not ask for this, do not share the code.";
        };
        return tr + "\n\n---\n\n" + en + "\n\nKursbul";
    }

    public static String invitationSubject() {
        return "Kursbul yönetici daveti / Kursbul manager invitation";
    }

    /** The token is the only secret in the mail. There is no link yet: the client app takes the token. */
    public static String invitationBody(ProviderInvitationEmail invitation) {
        boolean owner = invitation.role() == ProviderMemberRole.OWNER;
        String tr = "\"" + invitation.providerName() + "\" sağlayıcı sayfasını Kursbul'da yönetmeye davet edildiniz ("
                + (owner ? "sahip" : "personel") + " rolü).\nDavet kodunuz: " + invitation.token()
                + "\nKodu uygulamada \"Daveti kabul et\" bölümüne girin. Kod " + invitation.validDays()
                + " gün geçerlidir. Davet yalnızca bu e-posta adresiyle kayıtlı hesap tarafından kabul edilebilir. "
                + "Bu daveti beklemiyorsanız e-postayı yok sayabilirsiniz.";
        String en = "You were invited to manage the provider page \"" + invitation.providerName() + "\" on Kursbul ("
                + (owner ? "owner" : "staff") + " role).\nYour invitation code: " + invitation.token()
                + "\nEnter the code under \"Accept invitation\" in the app. It is valid for " + invitation.validDays()
                + " days and can only be accepted by the account registered with this email address. "
                + "If you did not expect this invitation, you can ignore this email.";
        return tr + "\n\n---\n\n" + en + "\n\nKursbul";
    }

    // ---------------------------------------------------------------- applications (doc 19)

    private static final java.time.format.DateTimeFormatter TRYOUT_FORMAT = java.time.format.DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm").withZone(java.time.ZoneId.of("Europe/Istanbul"));

    public static String applicationSubject(ApplicationNoticeEmail e) {
        return switch (e.kind()) {
            case SUBMITTED -> "Kursbul: başvurunuz alındı / Application received";
            case IN_REVIEW -> "Kursbul: başvurunuz inceleniyor / Application in review";
            case TRYOUT_INVITE -> "Kursbul: seçmelere davet / Tryout invitation";
            case ACCEPTED -> "Kursbul: başvurunuz kabul edildi / Application accepted";
            case REJECTED -> "Kursbul: başvurunuz sonuçlandı / Application update";
            case REMOVED -> "Kursbul: kurs kaydınız sona erdi / Removed from the course";
            case NEW_APPLICATION -> "Kursbul: yeni başvuru / New application";
            case NEW_MESSAGE -> "Kursbul: yeni mesajınız var / You have a new message";
        };
    }

    /** Short on purpose: the course name and what happened. No applicant name, no health data, no free text of the provider. */
    public static String applicationBody(ApplicationNoticeEmail e) {
        String course = "\"" + e.courseName() + "\"";
        String tryout = e.tryoutAt() == null ? "" : TRYOUT_FORMAT.format(e.tryoutAt());
        String place = e.tryoutPlace() == null ? "" : e.tryoutPlace();
        String tr = switch (e.kind()) {
            case SUBMITTED -> course + " kursuna başvurunuz alındı. Durumunu uygulamada \"Başvurularım\" bölümünden takip edebilirsiniz.";
            case IN_REVIEW -> course + " kursuna başvurunuz incelenmeye alındı.";
            case TRYOUT_INVITE -> course + " kursu için seçmelere davet edildiniz.\nTarih: " + tryout + "\nYer: " + place
                    + "\nAyrıntılar uygulamada \"Başvurularım\" bölümünde.";
            case ACCEPTED -> course + " kursuna başvurunuz kabul edildi.";
            case REJECTED -> course + " kursuna başvurunuz sonuçlandı. Ayrıntılar uygulamada \"Başvurularım\" bölümünde.";
            case REMOVED -> course + " kursundaki kaydınız sağlayıcı tarafından sonlandırıldı. Ayrıntılar uygulamada \"Başvurularım\" bölümünde.";
            case NEW_APPLICATION -> course + " kursunuza yeni bir başvuru geldi. Başvuruyu uygulamada inceleyebilirsiniz.";
            case NEW_MESSAGE -> "Kursbul'ta yeni bir mesajınız var. Okumak ve yanıtlamak için uygulamayı açın.";
        };
        String en = switch (e.kind()) {
            case SUBMITTED -> "Your application to " + course + " was received. Follow it under \"My applications\" in the app.";
            case IN_REVIEW -> "Your application to " + course + " is being reviewed.";
            case TRYOUT_INVITE -> "You are invited to the tryout for " + course + ".\nDate: " + tryout + "\nPlace: " + place
                    + "\nDetails are under \"My applications\" in the app.";
            case ACCEPTED -> "Your application to " + course + " was accepted.";
            case REJECTED -> "Your application to " + course + " has a result. Details are under \"My applications\" in the app.";
            case REMOVED -> "Your place in " + course + " was ended by the provider. Details are under \"My applications\" in the app.";
            case NEW_APPLICATION -> "A new application arrived for " + course + ". You can review it in the app.";
            case NEW_MESSAGE -> "You have a new message on Kursbul. Open the app to read and reply.";
        };
        return tr + "\n\n---\n\n" + en + "\n\nKursbul";
    }
    private static final String[] MONTHS_TR = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"};
    private static final String[] MONTHS_EN = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};

    /** "Kasım 2026": the month name in Turkish and the year. */
    public static String monthLabel(java.time.YearMonth month) {
        return MONTHS_TR[month.getMonthValue() - 1] + " " + month.getYear();
    }

    public static String monthlySummarySubject(java.time.YearMonth month) {
        return "Kursbul aylık özetiniz: " + monthLabel(month);
    }

    /** No provider name, no numbers and no person in the text: the figures are in the attached PDF only. */
    public static String monthlySummaryBody(java.time.YearMonth month) {
        String tr = "Kursbul aylık özetiniz: " + monthLabel(month)
                + "\nEkteki PDF, sağlayıcı sayfanızın bu aya ait özet raporudur. Rapor yalnızca toplu sayılar içerir; kimsenin adı veya iletişim bilgisi yer almaz."
                + "\nBu e-postayı almak istemiyorsanız sağlayıcı sayfanızın ayarlarından \"Aylık özet e-postası\" seçeneğini kapatabilirsiniz.";
        String en = "Your Kursbul monthly summary: " + MONTHS_EN[month.getMonthValue() - 1] + " " + month.getYear()
                + "\nThe attached PDF is the summary report of your provider page for this month. It holds totals only; no one's name or contact details.\n"
                + "If you do not want this email, turn off \"Monthly summary email\" in your provider page settings.";
        return tr + "\n\n---\n\n" + en + "\n\nKursbul";
    }
}
