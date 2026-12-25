from datetime import datetime
from typing import Annotated
from uuid import UUID

from pydantic import BaseModel, BeforeValidator, ConfigDict, Field

from app.schemas.community_text import normalize_community_text


class CommentCreateRequest(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)

    content: Annotated[
        str, Field(min_length=1, max_length=2000), BeforeValidator(normalize_community_text)
    ]


class CommentResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    post_id: UUID
    author_id: UUID
    author_nickname: str
    content: str
    created_at: datetime
