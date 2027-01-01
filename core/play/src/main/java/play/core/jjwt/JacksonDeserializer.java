/*
 * Copyright (C) 2014 jsonwebtoken.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package play.core.jjwt;

import io.jsonwebtoken.io.AbstractDeserializer;
import io.jsonwebtoken.lang.Assert;
import java.io.Reader;
import tools.jackson.databind.ObjectMapper;

/**
 * JJWT {@link io.jsonwebtoken.io.Deserializer} backed by a Jackson 3 {@link ObjectMapper}.
 *
 * <p>This is a trimmed down copy of {@code io.jsonwebtoken.jackson.io.JacksonDeserializer} from the
 * Jackson 3 support proposed for JJWT in <a
 * href="https://github.com/jwtk/jjwt/pull/1085">jwtk/jjwt#1085</a> (original work licensed under
 * the Apache License 2.0, see the header of this file). It is inlined in Play because no released
 * {@code jjwt-jackson} supports Jackson 3 yet (0.13.0 is Jackson 2 only). Only what Play needs is
 * kept: values are always read as plain {@link Object}s (maps, lists, strings, numbers...), the
 * claim type mapping support was dropped.
 *
 * <p>TODO: replace by {@code jjwt-jackson} once a release supports Jackson 3.
 *
 * <p>This class is internal to Play and may change or be removed at any time.
 */
public class JacksonDeserializer<T> extends AbstractDeserializer<T> {

  private final ObjectMapper objectMapper;

  /**
   * @param objectMapper the mapper to use for deserialization.
   */
  public JacksonDeserializer(ObjectMapper objectMapper) {
    Assert.notNull(objectMapper, "ObjectMapper cannot be null.");
    this.objectMapper = objectMapper;
  }

  @Override
  @SuppressWarnings("unchecked")
  protected T doDeserialize(Reader reader) throws Exception {
    return (T) objectMapper.readValue(reader, Object.class);
  }
}
