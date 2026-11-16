from uuid import UUID

from sqlalchemy import delete, func, select
from sqlalchemy.orm import Session

from app.models.interaction import PostFavorite, PostLike


class InteractionRepository:
    def __init__(self, session: Session) -> None:
        self.session = session

    def summary(self, user_id: UUID) -> tuple[list[UUID], list[UUID]]:
        liked = list(self.session.scalars(select(PostLike.post_id).where(PostLike.user_id == user_id)).all())
        favorited = list(
            self.session.scalars(select(PostFavorite.post_id).where(PostFavorite.user_id == user_id)).all()
        )
        return liked, favorited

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
        return int(self.session.scalar(select(func.count()).select_from(PostLike).where(PostLike.post_id == post_id)) or 0)
