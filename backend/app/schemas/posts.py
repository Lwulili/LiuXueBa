from datetime import datetime
from typing import Annotated, Literal
from uuid import UUID

from pydantic import BaseModel, BeforeValidator, ConfigDict, Field

from app.schemas.community_text import normalize_community_text

PostCategory = Literal["申请经验", "留学生活", "选校讨论", "就业交流"]


class PostCreateRequest(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)

    title: Annotated[
        str, Field(min_length=1, max_length=100), BeforeValidator(normalize_community_text)
    ]
    content: Annotated[
        str, Field(min_length=1, max_length=10000), BeforeValidator(normalize_community_text)
    ]
    category: PostCategory


class PostResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    title: str
    content: str
    category: PostCategory
    author_id: UUID
    author_nickname: str
    likes: int = 0
    created_at: datetime


class AdminPostResponse(PostResponse):
    is_hidden: bool
