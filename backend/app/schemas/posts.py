from datetime import datetime
from typing import Literal
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field, field_validator

PostCategory = Literal["申请经验", "留学生活", "选校讨论", "就业交流"]


class PostCreateRequest(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)

    title: str = Field(min_length=1, max_length=100)
    content: str = Field(min_length=1, max_length=10000)
    category: PostCategory

    @field_validator("title", "content")
    @classmethod
    def trim_required_text(cls, value: str) -> str:
        value = value.strip()
        if not value:
            raise ValueError("内容不能为空")
        return value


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
