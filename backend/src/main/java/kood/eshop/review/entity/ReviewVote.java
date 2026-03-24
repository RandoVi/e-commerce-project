package kood.eshop.review.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import kood.security.auth.entity.UserInfo;

/**
 * ReviewVote Entity - Tracks user votes on reviews
 * Prevents duplicate voting (one vote per user per review)
 */
@Entity
@Table(name = "review_votes", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "review_id", "user_id" }, name = "uk_review_user_vote")
})
public class ReviewVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private UserInfo user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoteType voteType; // HELPFUL or UNHELPFUL

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ReviewVote() {
    }

    public ReviewVote(Review review, UserInfo user, VoteType voteType) {
        this.review = review;
        this.user = user;
        this.voteType = voteType;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Review getReview() {
        return review;
    }

    public void setReview(Review review) {
        this.review = review;
    }

    public UserInfo getUser() {
        return user;
    }

    public void setUser(UserInfo user) {
        this.user = user;
    }

    public VoteType getVoteType() {
        return voteType;
    }

    public void setVoteType(VoteType voteType) {
        this.voteType = voteType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public enum VoteType {
        HELPFUL, UNHELPFUL
    }
}
