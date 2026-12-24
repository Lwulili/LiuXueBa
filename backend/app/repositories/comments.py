from uuid import UUID

from sqlalchemy import select
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.orm import Session, joinedload

from app.models.comment import Comment
from app.models.post import Post
from app.models.user import User


class CommentRepository:
    def __init__(self, session: Session) -> None:
        self.session = session

    def list_for_post(self, post_id: UUID) -> list[Comment]:
        statement = (
            select(Comment)
            .options(joinedload(Comment.author))
            .where(Comment.post_id == post_id)
            .order_by(Comment.created_at.asc(), Comment.id.asc())
        )
        return list(self.session.scalars(statement).all())

    def create(self, *, post_id: UUID, author: User, content: str) -> Comment:
        comment = Comment(post_id=post_id, author_id=author.id, author=author, content=content)
        try:
            self.session.add(comment)
            self.session.commit()
            self.session.refresh(comment)
        except SQLAlchemyError:
            self.session.rollback()
            raise
        return comment

    def list_by_author(self, author_id: UUID) -> list[Comment]:
        statement = (
            select(Comment)
            .join(Post, Post.id == Comment.post_id)
            .options(joinedload(Comment.author))
            .where(Comment.author_id == author_id, Post.is_hidden.is_(False))
            .order_by(Comment.created_at.desc(), Comment.id.desc())
        )
        return list(self.session.scalars(statement).all())
