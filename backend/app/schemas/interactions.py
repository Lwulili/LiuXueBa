from uuid import UUID

from pydantic import BaseModel


class InteractionState(BaseModel):
    post_id: UUID
    liked: bool
    favorited: bool
    likes: int


class InteractionSummary(BaseModel):
    liked_post_ids: list[UUID]
    favorited_post_ids: list[UUID]
