from uuid import UUID

from fastapi import APIRouter, HTTPException, status

from app.api.dependencies import CurrentUserDependency, SessionDependency
from app.models.comment import Comment
from app.repositories.comments import CommentRepository
from app.repositories.posts import PostRepository
from app.schemas.comments import CommentCreateRequest, CommentResponse

router = APIRouter(prefix="/posts/{post_id}/comments", tags=["评论"])


def response(comment: Comment) -> CommentResponse:
    return CommentResponse(
        id=comment.id,
        post_id=comment.post_id,
        author_id=comment.author_id,
        author_nickname=comment.author.nickname,
        content=comment.content,
        created_at=comment.created_at,
    )


@router.get("", response_model=list[CommentResponse])
def list_comments(post_id: UUID, session: SessionDependency) -> list[CommentResponse]:
    if PostRepository(session).get(post_id) is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="帖子不存在")
    comments = CommentRepository(session).list_for_post(post_id)
    return [response(comment) for comment in comments]


@router.post("", response_model=CommentResponse, status_code=status.HTTP_201_CREATED)
def create_comment(
    post_id: UUID,
    request: CommentCreateRequest,
    author: CurrentUserDependency,
    session: SessionDependency,
) -> CommentResponse:
    if PostRepository(session).get(post_id) is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="帖子不存在")
    comment = CommentRepository(session).create(
        post_id=post_id,
        author=author,
        content=request.content,
    )
    return response(comment)
