# Releasing

Pushing a version tag runs the [release workflow](.github/workflows/release.yml). It tests every platform, uploads signed
files to Maven Central, and drafts a GitHub release. Neither is public until you publish it.

**A version on Maven Central can't be changed, deleted or reused.** Check it before publishing: any mistake after that needs
a new version.

## Making a release

1. **Choose the version**, following [semantic versioning](https://semver.org). Before 1.0.0, increase the second number for
   changes that break existing code, and the third for anything else. Changes to the files in `api/` since the last release
   show what has changed in the public API.
2. **Prepare it** in a pull request:
   - set `version` in `build.gradle.kts`
   - update the version in the README's installation instructions. For the first release, replace the text saying that the
     library isn't published.
   - check [TECHDEBT.md](TECHDEBT.md) for anything that should be fixed first
3. **Merge it** once CI passes, and wait for CI to pass on `main` too.
4. **Tag it.** The tag is `v` and the version, and the workflow fails if they don't match.

   ```
   git switch main
   git pull
   git tag v0.1.0
   git push origin v0.1.0
   ```

5. **Wait for the workflow** to finish, in the repository's Actions tab.
6. **Check the upload** at [Deployments](https://central.sonatype.com/publishing/deployments). It should be validated, and have
   five components: `geodesy-kotlin`, and the same name ending in `-jvm`, `-js`, `-iosarm64` and `-iossimulatorarm64`.
7. **Publish the upload** there. It usually takes 10 to 30 minutes to be available to download.
8. **Publish the GitHub release:** edit the notes of the draft, then publish it.
9. **Check that it works** by using the new version from another project:

   ```kotlin
   implementation("io.github.sfeatherstone.geodesy:geodesy-kotlin:0.1.0")
   ```

## Trying it without releasing

This publishes to the local Maven repository, `~/.m2`, without needing a key. Another project can use it by adding
`mavenLocal()` to its repositories.

```
./gradlew publishToMavenLocal -PsignAllPublications=false
```

## If something goes wrong

- **The workflow failed for a temporary reason,** such as a network error: first drop any partial upload in Deployments, then
  use "Re-run failed jobs".
- **The upload worked but drafting the GitHub release failed:** use "Re-run failed jobs", which doesn't upload again. Keep the
  upload.
- **Something needs fixing, and the upload hasn't been published:** drop the upload in Deployments, and delete the draft
  release if there is one. Delete the tag, fix the problem on `main`, and tag it again.

  ```
  git push --delete origin v0.1.0
  git tag --delete v0.1.0
  ```

- **It has already been published:** leave the tag, and release the fix as a new version. Say in the GitHub release notes for
  the faulty version that it shouldn't be used.
