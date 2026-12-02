package com.courseman.api.mail;

import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;

/** Plain-text emails, Turkish first and English below, in one message (the account has no language setting yet). */
public final class EmailTemplates {

    private EmailTemplates() {
    }

    public static String subject(OneTimeCodePurpose purpose) {
        return switch (purpose) {
            case VERIFY_EMAIL -> "Courseman e-posta doğrulama kodu / Email verification code";
            case RESET_PASSWORD -> "Courseman şifre sıfırlama kodu / Password reset code";
            case DELETE_ACCOUNT -> "Courseman hesap silme kodu / Account deletion code";
            case DELETE_PROVIDER -> "Courseman sağlayıcı silme kodu / Provider deletion code";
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
        return tr + "\n\n---\n\n" + en + "\n\nCourseman";
    }

    public static String invitationSubject() {
        return "Courseman yönetici daveti / Courseman manager invitation";
    }

    /** The token is the only secret in the mail. There is no link yet: the client app takes the token. */
    public static String invitationBody(ProviderInvitationEmail invitation) {
        boolean owner = invitation.role() == ProviderMemberRole.OWNER;
        String tr = "\"" + invitation.providerName() + "\" sağlayıcı sayfasını Courseman'da yönetmeye davet edildiniz ("
                + (owner ? "sahip" : "personel") + " rolü).\nDavet kodunuz: " + invitation.token()
                + "\nKodu uygulamada \"Daveti kabul et\" bölümüne girin. Kod " + invitation.validDays()
                + " gün geçerlidir. Davet yalnızca bu e-posta adresiyle kayıtlı hesap tarafından kabul edilebilir. "
                + "Bu daveti beklemiyorsanız e-postayı yok sayabilirsiniz.";
        String en = "You were invited to manage the provider page \"" + invitation.providerName() + "\" on Courseman ("
                + (owner ? "owner" : "staff") + " role).\nYour invitation code: " + invitation.token()
                + "\nEnter the code under \"Accept invitation\" in the app. It is valid for " + invitation.validDays()
                + " days and can only be accepted by the account registered with this email address. "
                + "If you did not expect this invitation, you can ignore this email.";
        return tr + "\n\n---\n\n" + en + "\n\nCourseman";
    }
}
