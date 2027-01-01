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

import io.jsonwebtoken.io.AbstractSerializer;
import io.jsonwebtoken.lang.Assert;
import java.io.OutputStream;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;

/**
 * JJWT {@link io.jsonwebtoken.io.Serializer} backed by a Jackson 3 {@link ObjectMapper}.
 *
 * <p>This is a trimmed down copy of {@code io.jsonwebtoken.jackson.io.JacksonSerializer} from the
 * Jackson 3 support proposed for JJWT in <a
 * href="https://github.com/jwtk/jjwt/pull/1085">jwtk/jjwt#1085</a> (original work licensed under
 * the Apache License 2.0, see the header of this file). It is inlined in Play because no released
 * {@code jjwt-jackson} supports Jackson 3 yet (0.13.0 is Jackson 2 only). Only what Play needs is
 * kept: the JWK specific module and the custom constructors were dropped.
 *
 * <p>TODO: replace by {@code jjwt-jackson} once a release supports Jackson 3.
 *
 * <p>This class is internal to Play and may change or be removed at any time.
 */
public class JacksonSerializer<T> extends AbstractSerializer<T> {

  private final ObjectMapper objectMapper;

  /**
   * @param objectMapper the mapper to use for serialization.
   */
  public JacksonSerializer(ObjectMapper objectMapper) {
    Assert.notNull(objectMapper, "ObjectMapper cannot be null.");
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doSerialize(T t, OutputStream out) throws Exception {
    Assert.notNull(out, "OutputStream cannot be null.");
    ObjectWriter writer = this.objectMapper.writer().without(StreamWriteFeature.AUTO_CLOSE_TARGET);
    writer.writeValue(out, t);
  }
}
