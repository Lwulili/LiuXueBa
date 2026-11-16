from fastapi import APIRouter

from app.api.comments import response as comment_response
from app.api.dependencies import CurrentUserDependency, SessionDependency
from app.api.posts import response as post_response
from app.repositories.comments import CommentRepository
from app.repositories.interactions import InteractionRepository
from app.repositories.posts import PostRepository
from app.schemas.comments import CommentResponse
from app.schemas.posts import PostResponse

router = APIRouter(prefix="/me", tags=["我的内容"])


@router.get("/posts", response_model=list[PostResponse])
def my_posts(user: CurrentUserDependency, session: SessionDependency) -> list[PostResponse]:
    interactions = InteractionRepository(session)
    return [post_response(post, interactions.like_count(post.id)) for post in PostRepository(session).list_by_author(user.id)]


@router.get("/comments", response_model=list[CommentResponse])
def my_comments(user: CurrentUserDependency, session: SessionDependency) -> list[CommentResponse]:
    return [comment_response(comment) for comment in CommentRepository(session).list_by_author(user.id)]


@router.get("/favorites", response_model=list[PostResponse])
def my_favorites(user: CurrentUserDependency, session: SessionDependency) -> list[PostResponse]:
    interactions = InteractionRepository(session)
    return [post_response(post, interactions.like_count(post.id)) for post in PostRepository(session).list_favorited_by(user.id)]
