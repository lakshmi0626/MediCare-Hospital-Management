package com.medicare;

import com.medicare.entity.User;
import com.medicare.exception.ForbiddenException;
import com.medicare.repository.UserRepository;
import com.medicare.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationServiceUnitTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void rejectsMissingOrNonPositiveNotificationAndUserIds() {
        assertThatThrownBy(() -> notificationService.getUserNotifications(null))
                .isInstanceOf(com.medicare.exception.BadRequestException.class);
        assertThatThrownBy(() -> notificationService.getUnreadCount(0L))
                .isInstanceOf(com.medicare.exception.BadRequestException.class);
        assertThatThrownBy(() -> notificationService.markAllAsRead(-1L))
                .isInstanceOf(com.medicare.exception.BadRequestException.class);
        assertThatThrownBy(() -> notificationService.markAsRead(null, 1L))
                .isInstanceOf(com.medicare.exception.BadRequestException.class);
        assertThatThrownBy(() -> notificationService.markAsRead(1L, null))
                .isInstanceOf(com.medicare.exception.BadRequestException.class);
    }

    @Test
    void ignoresNotificationsWithMissingUserOrBlankRequiredText() {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        long before = notificationService.getUnreadCount(admin.getId());

        notificationService.notifyUser(null, "Title", "Message", "INFO", "/");
        notificationService.notifyUser(admin, null, "Message", "INFO", "/");
        notificationService.notifyUser(admin, "Title", "  ", "INFO", "/");

        assertThat(notificationService.getUnreadCount(admin.getId())).isEqualTo(before);
    }

    @Test
    void enforcesOwnershipAndMarksAllUnreadNotificationsRead() {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        User doctor = userRepository.findByUsername("dr.sharma").orElseThrow();

        long initialUnread = notificationService.getUnreadCount(admin.getId());
        notificationService.notifyUser(admin, "  Test Alert  ", "Body message", "billing", "/billing");
        notificationService.notifyUser(admin, "", "Ignored blank title", "info", "/");

        assertThat(notificationService.getUnreadCount(admin.getId())).isEqualTo(initialUnread + 1);

        Long latestId = notificationService.getUserNotifications(admin.getId()).get(0).id();
        assertThatThrownBy(() -> notificationService.markAsRead(latestId, doctor.getId()))
                .isInstanceOf(ForbiddenException.class);

        notificationService.markAllAsRead(admin.getId());
        assertThat(notificationService.getUnreadCount(admin.getId())).isZero();
    }
    @Test
    void boundsNotificationTypeAndRejectsExternalOrMalformedLinks() {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        notificationService.notifyUser(admin, "Safe link", "Message", "T".repeat(80), "//evil.example/path");

        var latest = notificationService.getUserNotifications(admin.getId()).get(0);
        assertThat(latest.type()).hasSize(40);
        assertThat(latest.linkPath()).isNull();

        notificationService.notifyUser(admin, "Internal link", "Message", "INFO", "  /billing  ");
        assertThat(notificationService.getUserNotifications(admin.getId()).get(0).linkPath())
                .isEqualTo("/billing");
    }

    @Test
    void normalizesNotificationTextAndDefaultsBlankTypes() {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        String longTitle = "T".repeat(250);
        String longMessage = "M".repeat(1200);

        notificationService.notifyUser(admin, longTitle, longMessage, "  ", null);

        var latest = notificationService.getUserNotifications(admin.getId()).get(0);
        assertThat(latest.title()).hasSize(180).isEqualTo("T".repeat(180));
        assertThat(latest.message()).hasSize(1000).isEqualTo("M".repeat(1000));
        assertThat(latest.type()).isEqualTo("INFO");
    }

}
