def normalize_community_text(value: object) -> object:
    if not isinstance(value, str):
        return value
    if "\x00" in value:
        raise ValueError("内容包含不支持的字符")
    try:
        value.encode("utf-8")
    except UnicodeEncodeError as error:
        raise ValueError("内容包含不支持的字符") from error
    return value.strip()
