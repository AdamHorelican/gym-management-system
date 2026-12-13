namespace GymWeb.Models;

public enum Role { Member, Trainer, Admin }

// the logged-in user, from the login answer
public class AppUser
{
    public int Id { get; set; }
    public string Name { get; set; } = "";
    public Role Role { get; set; }
}
