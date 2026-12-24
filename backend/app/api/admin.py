from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import select
from sqlalchemy.orm import joinedload

from app.api.dependencies import CurrentUserDependency, SessionDependency
from app.api.posts import response
from app.models.post import Post
from app.models.user import User
from app.repositories.interactions import InteractionRepository
from app.schemas.auth import UserResponse
from app.schemas.posts import AdminPostResponse

router = APIRouter(prefix="/admin", tags=["管理员"])


def require_admin(user: CurrentUserDependency) -> User:
    if user.role != "admin":
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="需要管理员权限")
    return user


AdminUserDependency = Annotated[User, Depends(require_admin)]


def _post_response(post: Post, likes: int) -> AdminPostResponse:
    return AdminPostResponse(**response(post, likes).model_dump(), is_hidden=post.is_hidden)


@router.get("/posts", response_model=list[AdminPostResponse])
def list_all_posts(
    user: AdminUserDependency,
    session: SessionDependency,
) -> list[AdminPostResponse]:
    posts = session.scalars(
        select(Post)
        .options(joinedload(Post.author))
        .order_by(Post.created_at.desc(), Post.id.desc())
    ).all()
    interaction = InteractionRepository(session)
    return [_post_response(post, interaction.like_count(post.id)) for post in posts]


def _set_visibility(post_id: UUID, hidden: bool, session: SessionDependency) -> AdminPostResponse:
    post = session.scalar(select(Post).options(joinedload(Post.author)).where(Post.id == post_id))
    if post is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="帖子不存在")
    post.is_hidden = hidden
    session.commit()
    session.refresh(post)
    return _post_response(post, InteractionRepository(session).like_count(post.id))


@router.post("/posts/{post_id}/hide", response_model=AdminPostResponse)
def hide_post(
    post_id: UUID, user: AdminUserDependency, session: SessionDependency
) -> AdminPostResponse:
    return _set_visibility(post_id, True, session)


@router.post("/posts/{post_id}/restore", response_model=AdminPostResponse)
def restore_post(
    post_id: UUID, user: AdminUserDependency, session: SessionDependency
) -> AdminPostResponse:
    return _set_visibility(post_id, False, session)


@router.get("/users", response_model=list[UserResponse])
def list_users(user: AdminUserDependency, session: SessionDependency) -> list[UserResponse]:
    return list(session.scalars(select(User).order_by(User.created_at.desc())).all())


@router.post("/users/{user_id}/active", response_model=UserResponse)
def set_user_active(
    user_id: UUID,
    active: bool,
    user: AdminUserDependency,
    session: SessionDependency,
) -> UserResponse:
    target = session.get(User, user_id)
    if target is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="用户不存在")
    if target.id == user.id and not active:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST, detail="不能停用当前管理员账号"
        )
    target.is_active = active
    session.commit()
    session.refresh(target)
    return target
