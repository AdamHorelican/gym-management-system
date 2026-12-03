using GymNotification.Model;
using Microsoft.EntityFrameworkCore;

namespace GymNotification.Data;

// EF Core connection to the Notification DB (the C# version of JPA)
public class NotificationDbContext : DbContext
{
    public NotificationDbContext(DbContextOptions<NotificationDbContext> options) : base(options)
    {
    }

    // the "notifications" table
    public DbSet<Notification> Notifications => Set<Notification>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.Entity<Notification>(entity =>
        {
            entity.ToTable("notifications");
            // the Java services send local time without a time zone, so it is saved the same way
            entity.Property(n => n.CreatedAt).HasColumnType("timestamp without time zone");
            // the member's notifications are always looked up by member id
            entity.HasIndex(n => n.MemberId);
        });
    }
}
