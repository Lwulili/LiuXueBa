from alembic import context
from sqlalchemy import create_engine, pool

from app.core.config import get_settings
from app.db.base import Base
from app.models.user import User  # noqa: F401 -- register table metadata for migrations
from app.models.post import Post  # noqa: F401 -- register table metadata for migrations
from app.models.comment import Comment  # noqa: F401 -- register table metadata for migrations
from app.models.interaction import PostFavorite, PostLike  # noqa: F401
from app.models.institution import Program, University  # noqa: F401

config = context.config
target_metadata = Base.metadata


def database_url() -> str:
    return config.attributes.get("database_url") or get_settings().database_url.get_secret_value()


if context.is_offline_mode():
    context.configure(
        url=database_url(),
        target_metadata=target_metadata,
        literal_binds=True,
        dialect_opts={"paramstyle": "named"},
        compare_type=True,
    )
    with context.begin_transaction():
        context.run_migrations()
else:
    engine = create_engine(database_url(), poolclass=pool.NullPool)
    try:
        with engine.connect() as connection:
            context.configure(
                connection=connection, target_metadata=target_metadata, compare_type=True
            )
            with context.begin_transaction():
                context.run_migrations()
    finally:
        engine.dispose()
