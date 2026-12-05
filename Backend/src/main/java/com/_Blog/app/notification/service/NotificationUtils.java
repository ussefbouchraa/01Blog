package com._Blog.app.notification.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com._Blog.app.comment.entity.Comment;
import com._Blog.app.exception.BlogExceptions.ForbiddenException;
import com._Blog.app.exception.BlogExceptions.ResourceNotFoundException;
import com._Blog.app.notification.entity.Notification;
import com._Blog.app.notification.repository.NotificationRepository;
import com._Blog.app.post.entity.Post;
import com._Blog.app.security.SecurityContext;
import com._Blog.app.subscription.repository.SubscriptionRepository;
import com._Blog.app.user.entity.User;

@Component
public class NotificationUtils {

    // SSE stream lifetime; EventSource reconnects automatically when it expires.
    private static final long SSE_TIMEOUT_MS = 30 * 60 * 1000L;

    private final NotificationRepository notificationRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SecurityContext securityContext;
    private final Map<Long, List<SseEmitter>> emittersByUser = new ConcurrentHashMap<>();

    public NotificationUtils(NotificationRepository notificationRepository,
            SubscriptionRepository subscriptionRepository, SecurityContext securityContext) {
        this.notificationRepository = notificationRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.securityContext = securityContext;
    }

    // ---- SSE: one stream per open tab, all grouped by user id ----

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emittersByUser.computeIfAbsent(userId, id -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable remove = () -> removeEmitter(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());

        sendEvent(userId, emitter, "connected", "ok");
        return emitter;
    }

    public void sendReadAll(Long userId) {
        sendEvent(userId, "notifications_read_all", "ok");
    }

    private void sendEvent(Long userId, String name, Object data) {
        List<SseEmitter> emitters = emittersByUser.get(userId);
        if (emitters == null) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            sendEvent(userId, emitter, name, data);
        }
    }

    private void sendEvent(Long userId, SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
        } catch (IOException | IllegalStateException exception) {
            removeEmitter(userId, emitter);
        }
    }

    private void removeEmitter(Long userId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByUser.get(userId);
        if (emitters == null) {
            return;
        }
        emitters.remove(emitter);
        if (emitters.isEmpty()) {
            emittersByUser.remove(userId);
        }
    }

    // ---- Create ----

    public Notification create(User actor, User recipient, Post relatedPost, String type, String message) {
        Notification notification = new Notification();
        notification.setActor(actor);
        notification.setRecipient(recipient);
        notification.setRelatedPost(relatedPost);
        notification.setType(type);
        notification.setMessage(message);
        notification.setCreatedAt(LocalDateTime.now());

        Notification saved = notificationRepository.save(notification);
        sendEvent(recipient.getId(), "notification", saved);
        return saved;
    }

    // POST → subscribers
    public void notifyFollowersOfNewPost(Post post) {
        subscriptionRepository.findByTargetIdOrderByCreatedAtAsc(post.getAuthor().getId()).stream()
                .map(subscription -> subscription.getSubscriber())
                .forEach(follower -> create(post.getAuthor(), follower, post, "new_post",
                        "@" + post.getAuthor().getUsername() + " published a new post"));
    }

    // LIKE → post author
    public void notifyPostAuthorOfLike(User actor, Post post) {
        if (!isOwnAction(actor, post)) {
            create(actor, post.getAuthor(), post, "like", "@" + actor.getUsername() + " liked your post");
        }
    }

    // COMMENT → post author
    public void notifyPostAuthorOfComment(User actor, Post post, String commentContent) {
        if (!isOwnAction(actor, post)) {
            create(actor, post.getAuthor(), post, "comment",
                    "@" + actor.getUsername() + " commented: " + snippet(commentContent));
        }
    }

    // FOLLOW → target user
    public void notifyTargetOfFollow(User target, User subscriber) {
        create(subscriber, target, null, "follow", "@" + subscriber.getUsername() + " started following you");
    }

    // ---- Retraction: undo the notification when the action that caused it is undone ----

    @Transactional
    public void removeLikeNotification(User actor, Post post) {
        deleteAndNotify(notificationRepository
                .findByRecipientIdAndActorIdAndRelatedPostIdAndTypeOrderByCreatedAtDesc(
                        post.getAuthor().getId(), actor.getId(), post.getId(), "like"));
    }

    @Transactional
    public void removeCommentNotification(Comment comment) {
        Post post = comment.getPost();
        User actor = comment.getAuthor();
        List<Notification> candidates = notificationRepository
                .findByRecipientIdAndActorIdAndRelatedPostIdAndTypeOrderByCreatedAtDesc(
                        post.getAuthor().getId(), actor.getId(), post.getId(), "comment");

        // Match the original text (edited comments may not match); fall back to the newest.
        String expected = "@" + actor.getUsername() + " commented: " + snippet(comment.getContent());
        Notification match = candidates.stream()
                .filter(notification -> expected.equals(notification.getMessage()))
                .findFirst()
                .orElse(candidates.isEmpty() ? null : candidates.get(0));

        if (match != null) {
            deleteAndNotify(List.of(match));
        }
    }

    @Transactional
    public void removeFollowNotification(User target, User subscriber) {
        deleteAndNotify(notificationRepository.findByRecipientIdAndActorIdAndTypeOrderByCreatedAtDesc(
                target.getId(), subscriber.getId(), "follow"));
    }

    // Post deletion removes new_post, like and comment notifications tied to it.
    @Transactional
    public void removePostNotifications(Post post) {
        deleteAndNotify(notificationRepository.findByRelatedPostId(post.getId()));
    }

    // User deletion removes notifications that user caused for other people.
    @Transactional
    public void removeNotificationsCausedBy(User actor) {
        deleteAndNotify(notificationRepository.findByActorId(actor.getId()));
    }

    // Owner of the notification or admin only.
    public void checkPermission(Notification notification) {
        if (!notification.getRecipient().getId().equals(securityContext.getId()) && !securityContext.isAdmin()) {
            throw new ForbiddenException("You are not allowed to modify this notification.");
        }
    }

    public Notification findNotification(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
    }

    private boolean isOwnAction(User actor, Post post) {
        return actor.getId().equals(post.getAuthor().getId());
    }

    private void deleteAndNotify(List<Notification> notifications) {
        for (Notification notification : notifications) {
            notificationRepository.delete(notification);
            sendEvent(notification.getRecipient().getId(), "notification_removed", notification.getId());
        }
    }

    private String snippet(String content) {
        if (content == null) {
            return "";
        }
        return content.length() <= 60 ? content : content.substring(0, 60) + "...";
    }
}
