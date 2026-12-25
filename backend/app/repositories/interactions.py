from uuid import UUID

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models.interaction import PostFavorite, PostLike
from app.models.post import Post


class InteractionRepository:
    def __init__(self, session: Session) -> None:
        self.session = session

    def summary(self, user_id: UUID) -> tuple[list[UUID], list[UUID]]:
        liked = (
            select(PostLike.post_id)
            .join(Post, Post.id == PostLike.post_id)
            .where(PostLike.user_id == user_id, Post.is_hidden.is_(False))
        )
        favorited = (
            select(PostFavorite.post_id)
            .join(Post, Post.id == PostFavorite.post_id)
            .where(PostFavorite.user_id == user_id, Post.is_hidden.is_(False))
        )
        return list(self.session.scalars(liked)), list(self.session.scalars(favorited))

    def toggle_like(self, post_id: UUID, user_id: UUID) -> bool:
        existing = self.session.get(PostLike, {"post_id": post_id, "user_id": user_id})
        if existing:
            self.session.delete(existing)
            liked = False
        else:
            self.session.add(PostLike(post_id=post_id, user_id=user_id))
            liked = True
        self.session.commit()
        return liked

    def toggle_favorite(self, post_id: UUID, user_id: UUID) -> bool:
        existing = self.session.get(PostFavorite, {"post_id": post_id, "user_id": user_id})
        if existing:
            self.session.delete(existing)
            favorited = False
        else:
            self.session.add(PostFavorite(post_id=post_id, user_id=user_id))
            favorited = True
        self.session.commit()
        return favorited

    def like_count(self, post_id: UUID) -> int:
        statement = select(func.count()).select_from(PostLike).where(PostLike.post_id == post_id)
        return self.session.scalar(statement) or 0

    def like_counts(self, post_ids: list[UUID]) -> dict[UUID, int]:
        if not post_ids:
            return {}
        statement = (
            select(PostLike.post_id, func.count())
            .where(PostLike.post_id.in_(post_ids))
            .group_by(PostLike.post_id)
        )
        return {post_id: count for post_id, count in self.session.execute(statement)}
