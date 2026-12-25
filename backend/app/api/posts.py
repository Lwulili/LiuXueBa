from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, HTTPException, Query, Response, status
from pydantic import AwareDatetime

from app.api.dependencies import CurrentUserDependency, SessionDependency
from app.models.post import Post
from app.repositories.interactions import InteractionRepository
from app.repositories.posts import PostRepository
from app.schemas.interactions import InteractionState, InteractionSummary
from app.schemas.posts import PostCategory, PostCreateRequest, PostResponse

router = APIRouter(prefix="/posts", tags=["帖子"])
MAX_POST_OFFSET = 1_000_000


def response(post: Post, likes: int = 0) -> PostResponse:
    return PostResponse(
        id=post.id,
        title=post.title,
        content=post.content,
        category=post.category,
        author_id=post.author_id,
        author_nickname=post.author.nickname,
        created_at=post.created_at,
        likes=likes,
    )


@router.get("", response_model=list[PostResponse])
def list_posts(
    session: SessionDependency,
    limit: Annotated[int, Query(ge=1, le=100)] = 50,
    offset: Annotated[int, Query(ge=0, le=MAX_POST_OFFSET)] = 0,
    category: PostCategory | None = None,
    before_created_at: AwareDatetime | None = None,
    before_id: UUID | None = None,
) -> list[PostResponse]:
    if (before_created_at is None) != (before_id is None) or (
        before_id is not None and offset != 0
    ):
        raise HTTPException(status_code=422, detail="分页参数不完整或不能同时使用")
    before = (
        (before_created_at, before_id)
        if before_created_at is not None and before_id is not None
        else None
    )
    posts = PostRepository(session).list(
        limit=limit, offset=offset, category=category, before=before
    )
    counts = InteractionRepository(session).like_counts([post.id for post in posts])
    return [response(post, counts.get(post.id, 0)) for post in posts]


@router.get("/interactions", response_model=InteractionSummary)
def interactions(user: CurrentUserDependency, session: SessionDependency) -> InteractionSummary:
    liked, favorited = InteractionRepository(session).summary(user.id)
    return InteractionSummary(liked_post_ids=liked, favorited_post_ids=favorited)


@router.get("/{post_id}", response_model=PostResponse)
def get_post(post_id: UUID, session: SessionDependency) -> PostResponse:
    post = PostRepository(session).get(post_id)
    if post is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="帖子不存在")
    return response(post, InteractionRepository(session).like_count(post.id))


def _require_post(post_id: UUID, session: SessionDependency) -> Post:
    post = PostRepository(session).get(post_id)
    if post is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="帖子不存在")
    return post


@router.post("/{post_id}/like", response_model=InteractionState)
def toggle_like(
    post_id: UUID, user: CurrentUserDependency, session: SessionDependency
) -> InteractionState:
    _require_post(post_id, session)
    repository = InteractionRepository(session)
    liked = repository.toggle_like(post_id, user.id)
    _, favorited_ids = repository.summary(user.id)
    return InteractionState(
        post_id=post_id,
        liked=liked,
        favorited=post_id in favorited_ids,
        likes=repository.like_count(post_id),
    )


@router.post("/{post_id}/favorite", response_model=InteractionState)
def toggle_favorite(
    post_id: UUID, user: CurrentUserDependency, session: SessionDependency
) -> InteractionState:
    _require_post(post_id, session)
    repository = InteractionRepository(session)
    repository.toggle_favorite(post_id, user.id)
    liked, favorited_ids = repository.summary(user.id)
    return InteractionState(
        post_id=post_id,
        liked=post_id in liked,
        favorited=post_id in favorited_ids,
        likes=repository.like_count(post_id),
    )


@router.post("", response_model=PostResponse, status_code=status.HTTP_201_CREATED)
def create_post(
    request: PostCreateRequest,
    author: CurrentUserDependency,
    session: SessionDependency,
) -> PostResponse:
    post = PostRepository(session).create(
        author=author,
        title=request.title,
        content=request.content,
        category=request.category,
    )
    return response(post, InteractionRepository(session).like_count(post.id))


@router.delete("/{post_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_post(
    post_id: UUID,
    user: CurrentUserDependency,
    session: SessionDependency,
) -> Response:
    post = session.get(Post, post_id)
    if post is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="帖子不存在")
    if post.author_id != user.id and user.role != "admin":
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="无权删除他人的帖子")
    PostRepository(session).delete(post)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
