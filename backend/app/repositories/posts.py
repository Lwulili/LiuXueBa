from __future__ import annotations

from datetime import datetime
from uuid import UUID

from sqlalchemy import select, tuple_
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.orm import Session, joinedload

from app.models.post import Post
from app.models.user import User


class PostRepository:
    def __init__(self, session: Session) -> None:
        self.session = session

    def list(
        self,
        *,
        limit: int,
        offset: int,
        category: str | None = None,
        before: tuple[datetime, UUID] | None = None,
    ) -> list[Post]:
        statement = (
            select(Post)
            .options(joinedload(Post.author))
            .where(Post.is_hidden.is_(False))
            .order_by(Post.created_at.desc(), Post.id.desc())
            .limit(limit)
            .offset(offset)
        )
        if category is not None:
            statement = statement.where(Post.category == category)
        if before is not None:
            statement = statement.where(tuple_(Post.created_at, Post.id) < before)
        return list(self.session.scalars(statement).all())

    def get(self, post_id: UUID) -> Post | None:
        statement = (
            select(Post)
            .options(joinedload(Post.author))
            .where(Post.id == post_id, Post.is_hidden.is_(False))
        )
        return self.session.scalar(statement)

    def create(self, *, author: User, title: str, content: str, category: str) -> Post:
        post = Post(
            author_id=author.id, author=author, title=title, content=content, category=category
        )
        try:
            self.session.add(post)
            self.session.commit()
            self.session.refresh(post)
        except SQLAlchemyError:
            self.session.rollback()
            raise
        return post

    def delete(self, post: Post) -> None:
        try:
            self.session.delete(post)
            self.session.commit()
        except SQLAlchemyError:
            self.session.rollback()
            raise

    def list_by_author(self, author_id: UUID) -> list[Post]:
        statement = (
            select(Post)
            .options(joinedload(Post.author))
            .where(Post.author_id == author_id, Post.is_hidden.is_(False))
            .order_by(Post.created_at.desc(), Post.id.desc())
        )
        return list(self.session.scalars(statement).all())

    def list_favorited_by(self, user_id: UUID) -> list[Post]:
        from app.models.interaction import PostFavorite

        statement = (
            select(Post)
            .join(PostFavorite, PostFavorite.post_id == Post.id)
            .options(joinedload(Post.author))
            .where(PostFavorite.user_id == user_id, Post.is_hidden.is_(False))
            .order_by(Post.created_at.desc(), Post.id.desc())
        )
        return list(self.session.scalars(statement).all())
