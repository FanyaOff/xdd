package net.minecraft.client.multiplayer.chat.report;

import com.mojang.authlib.minecraft.report.AbuseReport;
import com.mojang.authlib.minecraft.report.AbuseReportLimits;
import com.mojang.authlib.minecraft.report.ReportedEntity;
import com.mojang.datafixers.util.Either;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.reporting.SkinReportScreen;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import org.apache.commons.lang3.StringUtils;

public class SkinReport extends Report {
  private final Supplier<PlayerSkin> skinGetter;
  
  private SkinReport(UUID reportId, Instant createdAt, UUID reportedProfileId, Supplier<PlayerSkin> skinGetter) {
    super(reportId, createdAt, reportedProfileId);
    this.skinGetter = skinGetter;
  }
  
  public Supplier<PlayerSkin> getSkinGetter() {
    return this.skinGetter;
  }
  
  public SkinReport copy() {
    SkinReport result = new SkinReport(this.reportId, this.createdAt, this.reportedProfileId, this.skinGetter);
    result.comments = this.comments;
    result.reason = this.reason;
    result.attested = this.attested;
    return result;
  }
  
  public Screen createScreen(Screen lastScreen, ReportingContext context) {
    return new SkinReportScreen(lastScreen, context, this);
  }
  
  public static class Builder extends Report.Builder<SkinReport> {
    public Builder(SkinReport report, AbuseReportLimits limits) {
      super(report, limits);
    }
    
    public Builder(UUID reportedProfileId, Supplier<PlayerSkin> skin, AbuseReportLimits limits) {
      super(new SkinReport(UUID.randomUUID(), Instant.now(), reportedProfileId, skin), limits);
    }
    
    public boolean hasContent() {
      return (StringUtils.isNotEmpty(comments()) || reason() != null);
    }
    
    public Report.CannotBuildReason checkBuildable() {
      if (this.report.reason == null)
        return Report.CannotBuildReason.NO_REASON; 
      if (this.report.comments.length() > this.limits.maxOpinionCommentsLength())
        return Report.CannotBuildReason.COMMENT_TOO_LONG; 
      return super.checkBuildable();
    }
    
    public Either<Report.Result, Report.CannotBuildReason> build(ReportingContext reportingContext) {
      Report.CannotBuildReason error = checkBuildable();
      if (error != null)
        return Either.right(error); 
      String reason = Objects.<ReportReason>requireNonNull(this.report.reason).backendName();
      ReportedEntity reportedEntity = new ReportedEntity(this.report.reportedProfileId);
      PlayerSkin skin = this.report.skinGetter.get();
      ClientAsset.Texture texture = skin.body();
      ClientAsset.DownloadedTexture downloadedTexture = (ClientAsset.DownloadedTexture)texture;
      String skinUrl = (texture instanceof ClientAsset.DownloadedTexture) ? downloadedTexture.url() : null;
      AbuseReport abuseReport = AbuseReport.skin(this.report.comments, reason, skinUrl, reportedEntity, this.report.createdAt);
      return Either.left(new Report.Result(this.report.reportId, ReportType.SKIN, abuseReport));
    }
  }
}
