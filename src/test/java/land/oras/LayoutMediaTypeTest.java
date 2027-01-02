/*-
 * =LICENSE=
 * ORAS Java SDK
 * ===
 * Copyright (C) 2024 - 2026 ORAS
 * ===
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * =LICENSEEND=
 */

package land.oras;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import land.oras.utils.Const;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LayoutMediaTypeTest {
    @ParameterizedTest
    @ValueSource(strings = {"", "\"mediaType\":\"application/example\","})
    void shouldKeepOciDefaultsForMissingOrUnrecognizedMediaTypes(String mediaTypeField, @TempDir Path path) {
        OCILayout layout = OCILayout.Builder.builder().defaults(path).build();
        LayoutRef root = LayoutRef.parse(path.toString());
        Manifest manifest =
                Manifest.fromJson("""
                {"schemaVersion":2,%s"config":%s,"layers":[]}""".formatted(mediaTypeField, Config.empty().toJson()));
        layout.pushManifest(root.withTag("image"), manifest);
        layout.pushIndex(root.withTag("list"), Index.fromJson("""
                {"schemaVersion":2,%s"manifests":[]}""".formatted(mediaTypeField)));

        assertEquals(
                Const.DEFAULT_MANIFEST_MEDIA_TYPE,
                layout.probeDescriptor(root.withTag("image")).getMediaType());
        assertEquals(
                Const.DEFAULT_INDEX_MEDIA_TYPE,
                layout.probeDescriptor(root.withTag("list")).getMediaType());
    }

    @Test
    void shouldKeepDockerMediaTypesInLayoutDescriptors(@TempDir Path path) {
        OCILayout layout = OCILayout.Builder.builder().defaults(path).build();
        LayoutRef root = LayoutRef.parse(path.toString());
        Manifest manifest = Manifest.fromJson(
                Manifest.empty().toJson().replace(Const.DEFAULT_MANIFEST_MEDIA_TYPE, Const.DOCKER_MANIFEST_MEDIA_TYPE));
        Manifest pushed = layout.pushManifest(root.withTag("image"), manifest);
        Index index = Index.fromJson("""
                {"schemaVersion":2,"mediaType":"%s","manifests":[%s]}""".formatted(
                        Const.DOCKER_INDEX_MEDIA_TYPE, pushed.getDescriptor().toJson()));
        layout.pushIndex(root.withTag("list"), index);

        assertEquals(
                Const.DOCKER_INDEX_MEDIA_TYPE,
                layout.probeDescriptor(root.withTag("list")).getMediaType());
        assertEquals(
                Const.DOCKER_MANIFEST_MEDIA_TYPE,
                layout.probeDescriptor(root.withTag("image")).getMediaType());
    }
}
