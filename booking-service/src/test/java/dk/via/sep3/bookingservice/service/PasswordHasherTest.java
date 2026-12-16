package dk.via.sep3.bookingservice.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// NFR 7: passwords are only stored as hashes (a plain unit test, no Spring needed)
class PasswordHasherTest {

  @Test
  void hashIsNotThePasswordAndOnlyTheRightPasswordMatches() {
    String hash = PasswordHasher.hash("secret");

    assertThat(hash).doesNotContain("secret");
    assertThat(PasswordHasher.matches("secret", hash)).isTrue();
    assertThat(PasswordHasher.matches("Secret", hash)).isFalse();
  }

  @Test
  void samePasswordGivesDifferentHashes() {
    // every hash has its own random salt, so two members with the same password can not be spotted
    assertThat(PasswordHasher.hash("secret")).isNotEqualTo(PasswordHasher.hash("secret"));
  }

  @Test
  void textThatIsNotAHashNeverMatches() {
    assertThat(PasswordHasher.matches("secret", "secret")).isFalse();
    assertThat(PasswordHasher.matches(null, PasswordHasher.hash("secret"))).isFalse();
  }
}
