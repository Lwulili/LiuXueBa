from uuid import UUID

from fastapi.testclient import TestClient
from sqlalchemy import update

from app.application import create_app
from app.models.user import User

POST = {"title": "硕士项目怎么选？", "content": "想对比课程和申请要求。", "category": "选校讨论"}
COMMENT = {"content": "建议先看学校发布的课程清单。"}


def register_member(client, name):
    credentials = {"email": f"{name}@example.com", "password": "study2026"}
    registration = client.post("/auth/register", json={"username": name, **credentials})
    assert registration.status_code == 201
    login = client.post("/auth/login", json=credentials)
    assert login.status_code == 200
    headers = {"Authorization": f"Bearer {login.json()['access_token']}"}
    return registration.json()["id"], headers


def test_two_accounts_can_discuss_and_save_a_post_across_app_restarts(client, app_settings):
    author_id, author_headers = register_member(client, "author")
    reader_id, reader_headers = register_member(client, "reader")

    assert client.post("/posts", json=POST).status_code == 401
    created = client.post("/posts", json=POST, headers=author_headers)
    assert created.status_code == 201
    post = created.json()
    assert post["author_id"] == author_id
    assert "is_hidden" not in post
    post_id = post["id"]
    path = f"/posts/{post_id}"

    assert client.get(path).json() == post
    assert client.delete(path, headers=reader_headers).status_code == 403
    assert client.post(f"{path}/comments", json=COMMENT).status_code == 401
    assert client.post(f"{path}/favorite").status_code == 401
    comment = client.post(f"{path}/comments", json=COMMENT, headers=reader_headers)
    assert comment.status_code == 201
    comment_data = comment.json()
    assert comment_data["author_id"] == reader_id
    assert client.post(f"{path}/like", headers=reader_headers).json()["liked"] is True
    assert client.post(f"{path}/favorite", headers=reader_headers).json() == {
        "post_id": post_id,
        "liked": True,
        "favorited": True,
        "likes": 1,
    }

    with TestClient(create_app(app_settings)) as restarted_client:
        assert restarted_client.get(f"{path}/comments").json() == [comment_data]
        assert restarted_client.get("/me/comments", headers=reader_headers).json() == [comment_data]
        assert restarted_client.get("/me/favorites", headers=author_headers).json() == []
        favorite = restarted_client.get("/me/favorites", headers=reader_headers).json()
        assert [item["id"] for item in favorite] == [post_id]
        assert favorite[0]["likes"] == 1
        removed = restarted_client.post(f"{path}/favorite", headers=reader_headers)
        assert removed.json()["favorited"] is False
        assert restarted_client.post(f"{path}/like", headers=reader_headers).json()["likes"] == 0
        assert restarted_client.get("/me/favorites", headers=reader_headers).json() == []


def test_admin_hide_and_restore_preserve_interaction_history(client, database_engine):
    _, author_headers = register_member(client, "author")
    _, reader_headers = register_member(client, "reader")
    admin_id, admin_headers = register_member(client, "moderator")
    with database_engine.begin() as connection:
        connection.execute(update(User).where(User.id == UUID(admin_id)).values(role="admin"))

    created = client.post("/posts", json=POST, headers=author_headers)
    assert created.status_code == 201
    post_id = created.json()["id"]
    path = f"/posts/{post_id}"
    admin_path = f"/admin{path}"
    assert client.post(f"{path}/comments", json=COMMENT, headers=reader_headers).status_code == 201
    assert client.post(f"{path}/like", headers=reader_headers).status_code == 200
    assert client.post(f"{path}/favorite", headers=reader_headers).status_code == 200
    assert client.get("/admin/posts").status_code == 401
    assert client.post(f"{admin_path}/hide", headers=reader_headers).status_code == 403
    assert client.get("/admin/posts", headers=admin_headers).json()[0]["is_hidden"] is False

    hidden = client.post(f"{admin_path}/hide", headers=admin_headers)
    assert hidden.status_code == 200
    assert hidden.json()["is_hidden"] is True
    assert client.get("/admin/posts", headers=admin_headers).json() == [hidden.json()]
    assert client.get("/posts").json() == []
    assert client.get(path).status_code == 404
    assert client.get(f"{path}/comments").status_code == 404
    assert client.post(f"{path}/like", headers=reader_headers).status_code == 404
    assert client.get("/me/posts", headers=author_headers).json() == []
    assert client.get("/me/comments", headers=reader_headers).json() == []
    assert client.get("/me/favorites", headers=reader_headers).json() == []
    assert client.get("/posts/interactions", headers=reader_headers).json() == {
        "liked_post_ids": [],
        "favorited_post_ids": [],
    }

    restored = client.post(f"{admin_path}/restore", headers=admin_headers)
    assert restored.status_code == 200
    assert restored.json()["is_hidden"] is False
    assert client.get("/admin/posts", headers=admin_headers).json() == [restored.json()]
    assert client.get(path).json()["likes"] == 1
    assert client.get(f"{path}/comments").json()[0]["content"] == COMMENT["content"]
    assert client.get("/me/posts", headers=author_headers).json()[0]["id"] == post_id
    assert client.get("/me/comments", headers=reader_headers).json()[0]["post_id"] == post_id
    assert client.get("/me/favorites", headers=reader_headers).json()[0]["id"] == post_id
    assert client.get("/posts/interactions", headers=reader_headers).json() == {
        "liked_post_ids": [post_id],
        "favorited_post_ids": [post_id],
    }
